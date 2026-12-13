package com.periut.retronetwork.chunk.server;

import com.periut.retronetwork.chunk.ChunkChannels;
import com.periut.retronetwork.chunk.ChunkConfig;
import com.periut.retronetwork.chunk.RetroChunks;
import com.periut.retronetwork.chunk.mixin.server.ChunkDataPacketAccessor;
import com.periut.retronetwork.chunk.mixin.server.ConnectionChunkAccessor;
import com.periut.retronetwork.chunk.mixin.server.ServerPlayerEntityInvoker;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.ServerWorld;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.Deflater;

/**
 * Server-side chunk streaming that replaces vanilla's "one chunk per movement packet" in
 * {@code ServerPlayerEntity.playerTick} (see {@code ServerPlayerChunkMixin}).
 *
 * <p>Each server tick, after the ChunkMap has flushed its block changes, every player gets up to
 * {@code chunksPerTick} new chunks, picked nearest to where the player is NOW (vanilla sends in the order
 * the chunks were added: a spiral at join, but row by row when the player moves, behind any backlog). A
 * player stops getting new ones while {@code maxQueued} chunk packets (in compression or in its world
 * packet queue) or {@code maxQueuedKb} of unsent data are waiting, and, for a client that acks, while
 * {@code ackWindow} chunks are unacknowledged. The packets themselves are vanilla packet 51, so any client
 * reads them.
 *
 * <p>Off-thread compression: the chunk's bytes are copied on the main thread (the same copy vanilla
 * makes, ~0.1 ms) and deflated on a worker. The packet is queued on the main thread at a later tick. If a
 * block in the chunk changed in between (the ChunkMap already sent that change to the client, so the stale
 * snapshot would undo it on arrival) the job is thrown away and the chunk goes back to the front of the
 * player's queue. Chunks the player stopped tracking in between are dropped (the client got the unload).
 */
public final class ChunkSender {

	private ChunkSender() {}

	/** Raw bytes of a 16x128x16 column in packet 51: blocks, meta, block light, sky light. */
	public static final int RAW_SIZE = 16 * 128 * 16 * 5 / 2;

	static final class Job {
		final ServerPlayerEntity player;
		final ServerWorld world;
		final ChunkPos pos;
		final long key;
		final byte[] raw;
		/** Built with the snapshot: RetroAPI's modded blocks are read now, from the same moment as {@link #raw}. */
		final ChunkDataS2CPacket packet;
		volatile byte[] out;
		volatile int size;
		volatile boolean done;
		volatile long deflateNanos;
		boolean stale;
		boolean cancelled;

		Job(ServerPlayerEntity player, ServerWorld world, ChunkPos pos, long key, byte[] raw) {
			this.player = player;
			this.world = world;
			this.pos = pos;
			this.key = key;
			this.raw = raw;
			this.packet = new ChunkDataS2CPacket();
			this.packet.x = pos.x * 16;
			this.packet.y = 0;
			this.packet.z = pos.z * 16;
			this.packet.sizeX = 16;
			this.packet.sizeY = 128;
			this.packet.sizeZ = 16;
			// Vanilla bytes and modded blocks of one moment: filled at send time instead, a modded block written in
			// between (world generation does not mark the chunk, so the job does not go stale) arrived with the
			// old snapshot's meta nibble (basalt shown as marble) or over the old snapshot's air.
			((com.periut.retroapi.network.WorldChunkPacketAccess) this.packet).retroapi$populateExtended(
				((com.periut.retroapi.storage.ExtendedBlocksAccess) world.getChunk(pos.x, pos.z)).retroapi$getExtendedBlocks());
		}
	}

	/** Every job not yet sent or dropped, in submission order. Main thread only. */
	private static final List<Job> IN_FLIGHT = new ArrayList<>();
	/** (dimension, chunk) -> jobs snapshotting it, for block-change invalidation. Main thread only. */
	private static final Map<Long, List<Job>> BY_CHUNK = new HashMap<>();

	private static ExecutorService pool;
	private static final ThreadLocal<Deflater> DEFLATER = ThreadLocal.withInitial(() -> new Deflater(Deflater.DEFAULT_COMPRESSION));
	private static final ThreadLocal<byte[]> BUFFER = ThreadLocal.withInitial(() -> new byte[RAW_SIZE + 4096]);

	private static int tick;

	public static long key(int dimension, int chunkX, int chunkZ) {
		return ((long) (dimension & 0xFF) << 48) | (((long) chunkZ & 0xFFFFFFL) << 24) | ((long) chunkX & 0xFFFFFFL);
	}

	public static int currentTick() {
		return tick;
	}

	/**
	 * StationAPI's flattening stores chunks in sections (the vanilla {@code blocks} array is null) and sends its
	 * own chunk packet from vanilla's send path, so the paced sender, which copies the vanilla array into packet
	 * 51, cannot run there; vanilla's path (as StationAPI patches it) is used instead.
	 */
	private static final boolean STATIONAPI = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("stationapi");

	public static boolean active() {
		return !STATIONAPI && ChunkConfig.on(ChunkConfig.SERVER.sender);
	}

	private static synchronized ExecutorService pool() {
		if (pool == null) {
			int threads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() / 2));
			AtomicInteger n = new AtomicInteger();
			pool = Executors.newFixedThreadPool(threads, r -> {
				Thread t = new Thread(r, "RetroNetwork chunk deflate #" + n.incrementAndGet());
				t.setDaemon(true);
				t.setPriority(Thread.NORM_PRIORITY - 1);
				return t;
			});
		}
		return pool;
	}

	// ------------------------------------------------------------------ hooks

	/** End of {@code MinecraftServer.tick}, after {@code updateAllChunks}. */
	public static void tick(MinecraftServer server) {
		tick++;
		mainThread = Thread.currentThread();
		for (Object[] d; (d = DECORATED_ELSEWHERE.poll()) != null; ) rewritten((ServerWorld) d[0], (Long[]) d[1]);
		if (server.playerManager == null) return;
		if (!RESEND.isEmpty()) resend();
		completeJobs();
		List<ServerPlayerEntity> players = server.playerManager.players;
		boolean on = active();
		for (int i = 0; i < players.size(); i++) {
			ServerPlayerEntity player = players.get(i);
			PlayerChunkState state = ((ChunkPlayer) player).retronetwork$chunkState();
			if (on && !player.networkHandler.disconnected) startJobs(player, state);
			ChunkStats.trackFill(player, state);
		}
		ChunkStats.maybeReport(server);
	}

	/**
	 * The server's run loop between ticks (it wakes every millisecond): queue the columns the workers have
	 * finished, instead of holding them until the next tick. Main thread, outside {@code tick}.
	 */
	public static void betweenTicks() {
		if (!IN_FLIGHT.isEmpty()) completeJobs();
	}

	/** {@code ChunkMap.markBlockForUpdate}: a snapshot of that chunk taken before now is out of date. */
	public static void blockChanged(int dimension, int chunkX, int chunkZ) {
		if (BY_CHUNK.isEmpty()) return;
		List<Job> jobs = BY_CHUNK.get(key(dimension, chunkX, chunkZ));
		if (jobs != null) for (Job job : jobs) job.stale = true;
	}

	/**
	 * Whether a snapshot of this chunk is being compressed for this player. Its block changes are held back
	 * like those of a chunk still queued: they mark the job stale, and a stale job is sent again, fresh.
	 */
	public static boolean inFlight(ServerPlayerEntity player, ChunkPos pos) {
		if (BY_CHUNK.isEmpty()) return false;
		List<Job> jobs = BY_CHUNK.get(key(player.dimensionId, pos.x, pos.z));
		if (jobs != null) for (Job job : jobs) if (job.player == player && !job.cancelled) return true;
		return false;
	}

	/** {@code TrackedChunk.addPlayer}: the client was told to load this chunk (packet 50). */
	public static void chunkTracked(ServerPlayerEntity player, ChunkPos pos) {
		((ChunkPlayer) player).retronetwork$chunkState().tracked.add(key(0, pos.x, pos.z));
	}

	/** {@code TrackedChunk.removePlayer}: the client was told to unload it; never send it this snapshot. */
	public static void chunkUntracked(ServerPlayerEntity player, ChunkPos pos) {
		PlayerChunkState state = ((ChunkPlayer) player).retronetwork$chunkState();
		state.tracked.remove(key(0, pos.x, pos.z));
		state.undecoratedSince.remove(pos);
		if (IN_FLIGHT.isEmpty()) return;
		List<Job> jobs = BY_CHUNK.get(key(player.dimensionId, pos.x, pos.z));
		if (jobs != null) for (Job job : jobs) if (job.player == player) job.cancelled = true;
	}

	/** Nesting depth of {@code ServerChunkCache.decorate} on the decorating thread (decoration loads chunks, which decorate). */
	private static int decorating;
	private static Thread decoratingThread;
	/** Chunks written to during the current (outermost) decoration, keyed by {@link #key} with dimension 0. */
	private static final java.util.Set<Long> DECORATION_WRITES = new java.util.HashSet<>();
	private static long lastWrite = Long.MIN_VALUE;

	/** {@code ServerChunkCache.decorate} starts. */
	public static void decorateStart() {
		if (decorating++ == 0) {
			decoratingThread = Thread.currentThread();
			lastWrite = Long.MIN_VALUE;
		}
	}

	/** A block set without notification ({@code World.setBlockWithoutNotifyingNeighbors} and friends). */
	public static void worldWrite(int x, int z) {
		if (decorating == 0 || Thread.currentThread() != decoratingThread) return;
		long k = key(0, x >> 4, z >> 4);
		if (k != lastWrite) {
			lastWrite = k;
			DECORATION_WRITES.add(k);
		}
	}

	/**
	 * {@code ServerChunkCache.decorate} returned. The generator's decoration (trees, ores, mod structures such as
	 * RedPower volcanoes and marble) writes straight into the block arrays without a block update, so no client
	 * hears of it, and it writes into the neighbours too (vanilla's window is the chunks at +x/+z, RedPower's
	 * marble spreads in any direction). Vanilla decorates a chunk only once its +x/+z neighbours are loaded, so a
	 * chunk the player already received is written to whenever a neighbour loads after it: with the chunk queue
	 * loading one chunk at a time nearest first, that is most chunks, and whole quarter-chunk slabs of a volcano
	 * were missing or the wrong block on the client until it rejoined. Every player who already has (or is
	 * compressing) one of the chunks written gets it again.
	 */
	public static void decorateEnd(ServerWorld world) {
		if (--decorating > 0 || Thread.currentThread() != decoratingThread) return;
		decorating = 0;
		if (DECORATION_WRITES.isEmpty()) return;
		Long[] keys = DECORATION_WRITES.toArray(new Long[0]);
		DECORATION_WRITES.clear();
		if (!ChunkConfig.on(ChunkConfig.SERVER.resendDecorated)) return;
		if (mainThread != null && Thread.currentThread() != mainThread) {
			DECORATED_ELSEWHERE.add(new Object[] {world, keys});
			return;
		}
		rewritten(world, keys);
	}

	private static void rewritten(ServerWorld world, Long[] keys) {
		List<?> players = world.players;
		if (players.isEmpty()) return;
		for (long k : keys) {
			int cx = (int) (k << 40 >> 40), cz = (int) (k << 16 >> 40);
			ChunkPos pos = null;
			for (int i = 0; i < players.size(); i++) {
				if (!(players.get(i) instanceof ServerPlayerEntity player)) continue;
				PlayerChunkState state = ((ChunkPlayer) player).retronetwork$chunkState();
				if (!state.tracked.contains(k)) continue;
				if (pos == null) pos = new ChunkPos(cx, cz);
				if (player.pendingChunkUpdates.contains(pos)) continue; // not sent yet: it will go out as it is now
				ChunkStats.redecorated++;
				if (inFlight(player, pos)) {
					for (Job job : BY_CHUNK.get(key(player.dimensionId, cx, cz))) if (job.player == player) job.stale = true;
				} else {
					player.pendingChunkUpdates.add(pos);
				}
			}
		}
	}

	private static volatile Thread mainThread;
	private static final java.util.concurrent.ConcurrentLinkedQueue<Object[]> DECORATED_ELSEWHERE = new java.util.concurrent.ConcurrentLinkedQueue<>();

	/** Ack listener (network thread). */
	public static void acked(ServerPlayerEntity player, int count) {
		PlayerChunkState state = ((ChunkPlayer) player).retronetwork$chunkState();
		state.ackedPending.addAndGet(count);
	}

	/** Chunks clients asked for again (network thread in, main thread out): {player, x, z}. */
	private static final java.util.concurrent.ConcurrentLinkedQueue<Object[]> RESEND = new java.util.concurrent.ConcurrentLinkedQueue<>();

	/** Resend listener (network thread). */
	public static void resendAsked(ServerPlayerEntity player, int x, int z) {
		RESEND.add(new Object[] {player, x, z});
	}

	/**
	 * A client still has only the empty column of packet 50 for a chunk it was told to load: put the chunk back
	 * at the front of its send list, unless it is not tracked any more or is already on its way.
	 */
	private static void resend() {
		for (Object[] r; (r = RESEND.poll()) != null; ) {
			ServerPlayerEntity player = (ServerPlayerEntity) r[0];
			ChunkPos pos = new ChunkPos((Integer) r[1], (Integer) r[2]);
			if (player.networkHandler.disconnected) continue;
			if (!((ChunkPlayer) player).retronetwork$chunkState().tracked.contains(key(0, pos.x, pos.z))) continue;
			if (player.pendingChunkUpdates.contains(pos) || inFlight(player, pos)) continue;
			player.pendingChunkUpdates.add(0, pos);
			ChunkStats.resent++;
			RetroChunks.LOGGER.info("Chunk {}, {} sent again: {} still had it empty", pos.x, pos.z, player.name);
		}
	}

	// ------------------------------------------------------------------ sending

	private static void startJobs(ServerPlayerEntity player, PlayerChunkState state) {
		List<ChunkPos> pending = player.pendingChunkUpdates;
		if (pending.isEmpty()) return;
		state.absorbAcks();
		boolean acking = state.ackSeen && ServerPlayNetworking.isPlayReady(player, ChunkChannels.ACK);
		state.ackActive = acking;
		ConnectionChunkAccessor connection = (ConnectionChunkAccessor) player.networkHandler.connection;
		int budget = ChunkConfig.SERVER.chunksPerTick;
		int maxQueued = ChunkConfig.SERVER.maxQueued;
		int maxBytes = ChunkConfig.SERVER.maxQueuedKb * 1024;
		int window = ChunkConfig.SERVER.ackWindow;
		boolean async = ChunkConfig.on(ChunkConfig.SERVER.asyncCompression);
		ServerWorld world = player.server.getWorld(player.dimensionId);
		int cx = (int) Math.floor(player.x) >> 4;
		int cz = (int) Math.floor(player.z) >> 4;
		while (budget-- > 0 && !pending.isEmpty()) {
			// Packets waiting to be written, and (separately) columns still compressing: a job finishes in
			// well under a millisecond, so counting it as "queued" would cap the rate at maxQueued per tick.
			if (player.networkHandler.getBlockDataSendQueueSize() >= maxQueued) break;
			if (state.inFlight >= ChunkConfig.SERVER.chunksPerTick) break;
			if (connection.retronetwork$getSendQueueSize() >= maxBytes) break;
			if (acking && state.sent - state.acked + state.inFlight >= window) {
				// A client that registered the channel but stopped acking (option turned off) must not stall.
				if (tick - state.lastAckTick < 40) {
					state.windowStalls++;
					break;
				}
			}
			ChunkPos pos = pick(player, pending, state, world, cx, cz, ChunkConfig.on(ChunkConfig.SERVER.nearestFirst));
			if (pos == null) break;
			submit(player, state, world, pos, async);
		}
	}

	/**
	 * Whether a chunk nothing has loaded yet may be loaded (or generated) here, on the main thread, to send
	 * it. Vanilla's {@code TrackedChunk} loads every tracked chunk up front, so this never happens with it; a
	 * mod that loads tracked chunks in the background should set this to false, and the sender then simply
	 * waits for them, sending loaded ones meanwhile.
	 */
	public static volatile boolean loadOnMainThread = true;

	/** How long a chunk whose decoration is incomplete waits for it, at most (ticks). */
	private static final int UNDECORATED_WAIT = 40;

	/**
	 * Whether world generation is done writing into this chunk: it and its -x, -z and -x-z neighbours are
	 * decorated (decorating chunk (x, z) writes into x..x+1, z..z+1).
	 */
	private static boolean decorationDone(ServerWorld world, int x, int z) {
		for (int dx = -1; dx <= 0; dx++) {
			for (int dz = -1; dz <= 0; dz++) {
				if (!world.chunkCache.isChunkLoaded(x + dx, z + dz) || !world.chunkCache.getChunk(x + dx, z + dz).terrainPopulated) return false;
			}
		}
		return true;
	}

	/**
	 * The nearest (or first, in queue order) pending chunk that is already loaded. With Finished Chunks First, a
	 * chunk generation will still write into (see {@link #decorated}) waits up to {@link #UNDECORATED_WAIT}
	 * ticks for its neighbours to load, unless the player is right there: sent now it would be sent again.
	 */
	private static ChunkPos pick(ServerPlayerEntity player, List<ChunkPos> pending, PlayerChunkState state, ServerWorld world, int cx, int cz, boolean nearest) {
		boolean decoratedFirst = ChunkConfig.on(ChunkConfig.SERVER.decoratedFirst) && ChunkConfig.on(ChunkConfig.SERVER.resendDecorated);
		if (state.undecoratedSince.size() > 2 * pending.size() + 64) state.undecoratedSince.keySet().retainAll(new java.util.HashSet<>(pending));
		ChunkPos best = null, bestUnloaded = null;
		int bestD = Integer.MAX_VALUE, bestUnloadedD = Integer.MAX_VALUE;
		for (ChunkPos pos : pending) {
			int dx = pos.x - cx, dz = pos.z - cz;
			int d = nearest ? dx * dx + dz * dz : 0;
			if (world.chunkCache.isChunkLoaded(pos.x, pos.z)) {
				if (decoratedFirst && d < bestD && Math.max(Math.abs(dx), Math.abs(dz)) > 1 && !decorationDone(world, pos.x, pos.z)) {
					Integer since = state.undecoratedSince.putIfAbsent(pos, tick);
					if (since == null || tick - since < UNDECORATED_WAIT) continue;
				}
				if (d < bestD) {
					bestD = d;
					best = pos;
					if (!nearest) break;
				}
			} else if (d < bestUnloadedD) {
				bestUnloadedD = d;
				bestUnloaded = pos;
			}
		}
		// RetroTweaks' Server Chunk Queue loads tracked chunks between ticks: wait for it rather than load here,
		// but make sure it knows about this one (see ServerChunkQueue.want).
		if (best == null && bestUnloaded != null && com.periut.retrotweaks.feature.threading.ServerChunkQueue.enabled()) {
			((com.periut.retrotweaks.feature.threading.ServerChunkQueue.Host) (Object) world.chunkCache).retrotweaks$chunkQueue().want(player, bestUnloaded);
		}
		if (best == null && loadOnMainThread && !com.periut.retrotweaks.feature.threading.ServerChunkQueue.enabled()) best = bestUnloaded;
		if (best != null) {
			pending.remove(best);
			state.undecoratedSince.remove(best);
		}
		return best;
	}

	private static void submit(ServerPlayerEntity player, PlayerChunkState state, ServerWorld world, ChunkPos pos, boolean async) {
		long t0 = System.nanoTime();
		byte[] raw = world.getChunkData(pos.x * 16, 0, pos.z * 16, 16, 128, 16);
		Job job = new Job(player, world, pos, key(player.dimensionId, pos.x, pos.z), raw);
		// A chunk whose off-thread snapshot went stale (blocks there change every tick: water, machines) is
		// compressed and sent within this tick instead, so it can never starve.
		if (!async || state.syncNext.remove(pos)) {
			deflate(job);
			ChunkStats.mainNanos += System.nanoTime() - t0;
			if (job.out != null) send(player, state, job);
			return;
		}
		IN_FLIGHT.add(job);
		BY_CHUNK.computeIfAbsent(job.key, k -> new ArrayList<>(1)).add(job);
		state.inFlight++;
		ChunkStats.mainNanos += System.nanoTime() - t0;
		pool().execute(() -> deflate(job));
	}

	private static void deflate(Job job) {
		long t0 = System.nanoTime();
		try {
			Deflater deflater = DEFLATER.get();
			byte[] buffer = BUFFER.get();
			deflater.reset();
			deflater.setInput(job.raw);
			deflater.finish();
			int size = 0;
			while (!deflater.finished()) {
				if (size == buffer.length) {
					buffer = java.util.Arrays.copyOf(buffer, buffer.length * 2);
					BUFFER.set(buffer);
				}
				size += deflater.deflate(buffer, size, buffer.length - size);
			}
			job.out = java.util.Arrays.copyOf(buffer, size);
			job.size = size;
			if (ChunkStats.FORMAT_STATS) ChunkStats.sampleFormat(job.raw, size);
		} catch (Throwable t) {
			RetroChunks.LOGGER.error("Chunk compression failed for {}, {}", job.pos.x, job.pos.z, t);
			job.out = null;
		} finally {
			job.deflateNanos = System.nanoTime() - t0;
			job.done = true;
		}
	}

	private static void completeJobs() {
		if (IN_FLIGHT.isEmpty()) return;
		for (Iterator<Job> it = IN_FLIGHT.iterator(); it.hasNext(); ) {
			Job job = it.next();
			if (!job.done) continue;
			it.remove();
			List<Job> same = BY_CHUNK.get(job.key);
			if (same != null) {
				same.remove(job);
				if (same.isEmpty()) BY_CHUNK.remove(job.key);
			}
			ServerPlayerEntity player = job.player;
			PlayerChunkState state = ((ChunkPlayer) player).retronetwork$chunkState();
			state.inFlight--;
			ChunkStats.workerNanos += job.deflateNanos;
			if (job.cancelled || player.networkHandler.disconnected || player.world != job.world) {
				ChunkStats.dropped++;
				continue;
			}
			if (job.stale || job.out == null) {
				// Send a fresh snapshot instead, before anything farther away.
				ChunkStats.restarted++;
				state.syncNext.add(job.pos);
				if (!player.pendingChunkUpdates.contains(job.pos)) player.pendingChunkUpdates.add(0, job.pos);
				continue;
			}
			send(player, state, job);
		}
	}

	private static void send(ServerPlayerEntity player, PlayerChunkState state, Job job) {
		ChunkDataS2CPacket packet = job.packet;
		packet.chunkData = job.out;
		((ChunkDataPacketAccessor) packet).retronetwork$setChunkDataSize(job.size);
		// A re-add while this was compressing put it back in the queue; this packet answers that too.
		player.pendingChunkUpdates.remove(job.pos);
		player.networkHandler.sendPacket(packet);
		state.sent++;
		ChunkStats.chunkSent(state, job.size);
		// Same as vanilla's playerTick: the chunk's block entities right after it.
		List<BlockEntity> list = job.world.getBlockEntities(job.pos.x * 16, 0, job.pos.z * 16, job.pos.x * 16 + 16, 128, job.pos.z * 16 + 16);
		for (int k = 0; k < list.size(); k++) {
			((ServerPlayerEntityInvoker) player).retronetwork$updateBlockEntity(list.get(k));
		}
	}
}
