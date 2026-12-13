package com.periut.retrotweaks.feature.threading;

import com.periut.retrotweaks.RetroTweaks;
import com.periut.retrotweaks.compat.Mods;
import com.periut.retrotweaks.config.Config;

import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.FixedBiomeSource;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.gen.chunk.NetherChunkGenerator;
import net.minecraft.world.gen.chunk.OverworldChunkGenerator;
import net.minecraft.world.gen.chunk.SkyChunkGenerator;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Builds the terrain of chunks the game is about to ask for on a second thread. One per chunk cache.
 *
 * <p>Only the pure part of generation moves: noise, surface and caves ({@code generator.getChunk}), which
 * is a function of the seed and the chunk position. Decoration, loading from disk and everything else
 * that touches the world stay on the main thread, in vanilla's order.
 *
 * <p>A generation thread never shares mutable state with the main one or with another. Each job borrows
 * a generator of its own (a "twin") and the {@link BiomeSource} that goes with it, and the three world calls terrain generation makes are
 * answered for it by {@code WorldThreadingMixin} without reading the world. That only holds for
 * generators whose code is known, so anything but the three vanilla ones is left alone.
 *
 * <p>StationAPI adds two pieces of state that are static, and so shared whatever instance is used: its
 * biome providers, reached from {@code BiomeSource.getBiomesInArea}, and the height interpolators in
 * {@code WorldGeneratorImpl.updateNoise}. Both threads take {@link #STATION_LOCK} around those two calls
 * ({@code BiomeSourceStationLockMixin} here, {@code StationWorldGenLockMixin} in retroapi-stationapi); noise, surface and caves, the
 * bulk of a chunk, still run side by side.
 *
 * <p>What to build is learnt from the game: each time a chunk really has to be generated, its unloaded
 * neighbours are queued. Walking through terrain that is already saved therefore costs nothing.
 */
public final class ChunkPregen {

	/** How far around a freshly generated chunk to build ahead. */
	private static final int AHEAD = 3;
	/** Most chunks kept waiting to be adopted, about 100 KB each. The eldest is dropped past this. */
	private static final int MAX_JOBS = 160;

	/** The generation thread. Carries the biome source its current job must see instead of the world's. */
	public static final class GenThread extends Thread {
		public BiomeSource biomes;

		GenThread(Runnable task) {
			super(task, "RetroTweaks worldgen");
			this.setDaemon(true);
			this.setPriority(Thread.NORM_PRIORITY - 1);
		}
	}

	/** Read once: the pool is sized at startup, which is why the option is marked as needing a restart. */
	private static final int THREADS = Math.max(1, Math.min(4, Config.SYSTEM.worldGenThreads));

	// Gone after a minute idle.
	private static final ThreadPoolExecutor EXECUTOR = new ThreadPoolExecutor(THREADS, THREADS, 60L, TimeUnit.SECONDS,
		new LinkedBlockingQueue<>(), GenThread::new);

	static {
		EXECUTOR.allowCoreThreadTimeOut(true);
	}

	/** Guards StationAPI's static biome and height samplers. Never held across anything that waits. */
	public static final ReentrantLock STATION_LOCK = new ReentrantLock();

	private static final ChunkPregen UNSUPPORTED = new ChunkPregen(null, null);

	/** A generator and the biome source it reads, used by one thread at a time. */
	private record Twin(ChunkSource generator, BiomeSource biomes) {}

	private final World world;
	/** One twin per thread, so a job always finds one free. Null when this world is unsupported. */
	private final Queue<Twin> twins;
	private volatile boolean failed;

	/** Main thread only. Oldest first, so the cap drops what the player walked away from. */
	private final Map<Long, Job> jobs = new LinkedHashMap<>() {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, Job> eldest) {
			if (this.size() <= MAX_JOBS) {
				return false;
			}
			eldest.getValue().claimed.set(true);
			return true;
		}
	};

	private ChunkPregen(World world, Queue<Twin> twins) {
		this.world = world;
		this.twins = twins;
	}

	/** Main thread. Never null; an unsupported generator gets an instance that does nothing. */
	public static ChunkPregen create(World world, ChunkSource generator) {
		if (generator == null || !isVanilla(generator.getClass())) {
			return UNSUPPORTED;
		}
		// Half of the StationAPI lock lives in the compat mod, next to the class it guards.
		if (Mods.HAS_STATIONAPI && !Mods.isLoaded("retroapi-stationapi")) {
			return UNSUPPORTED;
		}
		Queue<Twin> twins = new ConcurrentLinkedQueue<>();
		for (int i = 0; i < THREADS; i++) {
			BiomeSource copy = copyBiomes(world, generator);
			ChunkSource twin = world.dimension.createChunkGenerator();
			if (copy == null || twin.getClass() != generator.getClass()) {
				return UNSUPPORTED;
			}
			twins.add(new Twin(twin, copy));
		}
		return new ChunkPregen(world, twins);
	}

	/** A biome source no other thread uses, or null when the world's is of a kind that cannot be copied. */
	private static BiomeSource copyBiomes(World world, ChunkSource generator) {
		BiomeSource source = world.getBiomeSource();
		if (generator.getClass() == NetherChunkGenerator.class) {
			// Nether terrain never samples a biome, so whatever source the dimension has is never touched.
			return source;
		}
		if (source.getClass() == BiomeSource.class) {
			return new BiomeSource(world);
		}
		if (source.getClass() == FixedBiomeSource.class) {
			Biome biome = source.getBiomesInArea(new Biome[1], 0, 0, 1, 1)[0];
			return new FixedBiomeSource(biome, source.temperatureMap[0], source.downfallMap[0]);
		}
		return null;
	}

	private static boolean isVanilla(Class<?> generator) {
		return generator == OverworldChunkGenerator.class || generator == NetherChunkGenerator.class
			|| generator == SkyChunkGenerator.class;
	}

	/** Main thread: the prebuilt terrain for this chunk, or null to generate it the vanilla way. */
	public Chunk take(int x, int z) {
		Job job = this.jobs.remove(key(x, z));
		if (job == null || job.claimed.compareAndSet(false, true)) {
			// Not asked for, or still waiting its turn: building it here is quicker than queueing behind others.
			return null;
		}
		Chunk chunk = job.result.join();
		if (chunk != null) {
			this.lightEdges(chunk);
		}
		return chunk;
	}

	/** Main thread: whether a generation thread has this chunk's terrain queued or under way. */
	public boolean building(int x, int z) {
		Job job = this.jobs.get(key(x, z));
		return job != null && !job.result.isDone();
	}

	/**
	 * Main thread: whether a generation thread is building this chunk's terrain right now. Loading it
	 * now would wait for that thread; a job still queued is simply taken over by {@link #take}.
	 */
	public boolean running(int x, int z) {
		Job job = this.jobs.get(key(x, z));
		return job != null && job.claimed.get() && !job.result.isDone();
	}

	/** Main thread: queues the unloaded neighbours of a chunk that just had to be generated. */
	public void ahead(ChunkSource cache, int x, int z) {
		if (this.twins == null || this.failed) {
			return;
		}
		for (int dx = -AHEAD; dx <= AHEAD; dx++) {
			for (int dz = -AHEAD; dz <= AHEAD; dz++) {
				long key = key(x + dx, z + dz);
				if (!cache.isChunkLoaded(x + dx, z + dz) && !this.jobs.containsKey(key)) {
					Job job = new Job(x + dx, z + dz);
					this.jobs.put(key, job);
					EXECUTOR.execute(job);
				}
			}
		}
	}

	/**
	 * Main thread: queues one chunk a player is waiting for ({@code ServerChunkQueue}), so its terrain is
	 * built while the main thread works through nearer ones. Returns whether it queued a new job.
	 */
	public boolean request(ChunkSource cache, int x, int z) {
		if (this.twins == null || this.failed) {
			return false;
		}
		long key = key(x, z);
		if (this.jobs.containsKey(key) || cache.isChunkLoaded(x, z)) {
			return false;
		}
		Job job = new Job(x, z);
		this.jobs.put(key, job);
		EXECUTOR.execute(job);
		return true;
	}

	/** Jobs queued and not yet started, across every world. Lets a caller avoid burying the pool. */
	public static int backlog() {
		return EXECUTOR.getQueue().size();
	}

	/**
	 * What {@code Chunk.populateHeightMap} would have queued had it run here: vanilla compares each border
	 * column with its neighbour in the next chunk and queues a sky-light update for the difference. Columns
	 * facing inward, or facing a chunk that is not loaded, queue nothing in vanilla either.
	 */
	private void lightEdges(Chunk chunk) {
		if (this.world.dimension.hasCeiling) {
			return;
		}
		for (int i = 0; i < 16; i++) {
			this.lightGap(chunk, i, 0, 0, -1);
			this.lightGap(chunk, i, 15, 0, 1);
			this.lightGap(chunk, 0, i, -1, 0);
			this.lightGap(chunk, 15, i, 1, 0);
		}
	}

	private void lightGap(Chunk chunk, int localX, int localZ, int dx, int dz) {
		int height = chunk.getHeight(localX, localZ);
		int x = chunk.x * 16 + localX + dx;
		int z = chunk.z * 16 + localZ + dz;
		int top = this.world.getTopY(x, z);
		if (top != height) {
			this.world.queueLightUpdate(LightType.SKY, x, Math.min(top, height), z, x, Math.max(top, height), z);
		}
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	private final class Job implements Runnable {
		final int x;
		final int z;
		/** Set by whoever gets there first: the worker starting it, or the main thread giving up on it. */
		final AtomicBoolean claimed = new AtomicBoolean();
		final CompletableFuture<Chunk> result = new CompletableFuture<>();

		Job(int x, int z) {
			this.x = x;
			this.z = z;
		}

		@Override
		public void run() {
			if (!this.claimed.compareAndSet(false, true)) {
				return;
			}
			GenThread thread = (GenThread) Thread.currentThread();
			Twin twin = ChunkPregen.this.twins.poll();
			thread.biomes = twin.biomes();
			try {
				this.result.complete(twin.generator().getChunk(this.x, this.z));
			} catch (Throwable t) {
				// The main thread generates this one itself, and no more are queued for this world.
				ChunkPregen.this.failed = true;
				RetroTweaks.LOGGER.error("Threaded world gen failed at chunk {}, {}; disabled for this world", this.x, this.z, t);
				this.result.complete(null);
			} finally {
				thread.biomes = null;
				ChunkPregen.this.twins.add(twin);
			}
		}
	}
}
