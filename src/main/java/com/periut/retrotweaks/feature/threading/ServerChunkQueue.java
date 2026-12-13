package com.periut.retrotweaks.feature.threading;

import com.periut.retrotweaks.config.Config;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.ServerWorld;
import net.minecraft.world.chunk.ChunkSource;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * "Server Chunk Queue": the chunks entering a player's view are loaded later, nearest first and on a time
 * budget, instead of all at once inside the packet that moved the player. One per server chunk cache, main
 * thread only.
 *
 * <p>Vanilla's {@code ChunkMap} loads, generates and decorates every chunk of a new view row the moment it
 * is tracked: 441 of them on join, a row of 21 in the middle of a movement packet each time a player
 * crosses a chunk border. With several players exploring new land that is seconds of main thread, and every
 * packet queued behind it (a dig, a click, the next move) waits that long. Here a tracked chunk that is not
 * loaded yet is only noted; the player is told about it (the pre-chunk packet, as before) but the chunk is
 * kept off the player's send list until it has been loaded, so neither vanilla's sender nor a replacement
 * ever builds a packet from a chunk that is not there. It is loaded by {@link #work}: from the tick on
 * {@code Chunk Budget}, and between ticks one chunk at a time while the server would otherwise sleep, so
 * player packets are applied between any two chunks.
 *
 * <p>Like modern versions, chunk access never waits on a terrain future: chunks whose terrain a generation
 * thread is still building are skipped until it is done, and the nearest waiting ones are handed to those
 * threads ahead of time. Loading, decoration and lighting still happen on the main thread, in vanilla's
 * code, one complete load at a time; only <em>when</em> changes. Chunks within {@link #URGENT} of a player
 * are loaded at once, as vanilla does, so a player never stands in a chunk the server does not have.
 */
public final class ServerChunkQueue {

	/** Implemented on the server chunk cache by mixin. */
	public interface Host {
		ServerChunkQueue retrotweaks$chunkQueue();

		/** Loads one waiting chunk, if one is ready to load. Returns whether it did. */
		boolean retrotweaks$queueSlice();
	}

	/** Chunks this close to a player are never deferred. */
	public static final int URGENT = 2;

	private final ServerWorld world;
	private final ChunkSource cache;
	/** Whether a chunk is saved, so its terrain is never built ahead for nothing. Null: unknown, build nothing. */
	private final java.util.function.BiPredicate<Integer, Integer> saved;
	/** Chunk key -> players waiting for it to be loaded before it goes on their send list. Main thread only. */
	private final Map<Long, List<ServerPlayerEntity>> waiting = new LinkedHashMap<>();

	public static int loadedByQueue;
	public static int loadedUrgent;

	public ServerChunkQueue(ServerWorld world, ChunkSource cache, java.util.function.BiPredicate<Integer, Integer> saved) {
		this.world = world;
		this.cache = cache;
		this.saved = saved;
	}

	public static boolean enabled() {
		return Boolean.TRUE.equals(Config.SYSTEM.serverChunkQueue);
	}

	public int size() {
		return this.waiting.size();
	}

	/** {@code TrackedChunk.<init>}: true when the load was deferred, false to load now as vanilla does. */
	public boolean defer(int x, int z) {
		if (!enabled() || this.cache.isChunkLoaded(x, z) || ChunkLoadAhead.distance(this.world, x, z) <= URGENT) {
			return false;
		}
		this.waiting.computeIfAbsent(key(x, z), k -> new ArrayList<>(1));
		return true;
	}

	/** {@code TrackedChunk.addPlayer}: true when the chunk is not loaded yet and the send is held back. */
	public boolean hold(ServerPlayerEntity player, ChunkPos pos) {
		List<ServerPlayerEntity> players = this.waiting.get(key(pos.x, pos.z));
		if (players == null || this.cache.isChunkLoaded(pos.x, pos.z)) {
			return false;
		}
		if (!players.contains(player)) {
			players.add(player);
		}
		return true;
	}

	/**
	 * A chunk on the player's send list that is not loaded and that nothing is loading (unloaded after it was
	 * listed, or listed past {@link #hold}): the sender never loads one itself while the queue is on, so
	 * without this it waited forever and the client kept the empty column of packet 50.
	 */
	public void want(ServerPlayerEntity player, ChunkPos pos) {
		if (this.cache.isChunkLoaded(pos.x, pos.z)) {
			return;
		}
		List<ServerPlayerEntity> players = this.waiting.computeIfAbsent(key(pos.x, pos.z), k -> new ArrayList<>(1));
		if (!players.contains(player)) {
			players.add(player);
		}
	}

	/** {@code TrackedChunk.removePlayer}: the player no longer wants it; nobody left means nothing to load. */
	public void release(ServerPlayerEntity player, ChunkPos pos) {
		long key = key(pos.x, pos.z);
		List<ServerPlayerEntity> players = this.waiting.get(key);
		if (players != null) {
			players.remove(player);
			if (players.isEmpty()) {
				this.waiting.remove(key);
			}
		}
	}

	/** {@code ServerChunkCache.loadChunk} returned, whoever asked: whoever waited for it may now be sent it. */
	public void loaded(int x, int z) {
		if (this.waiting.isEmpty()) {
			return;
		}
		List<ServerPlayerEntity> players = this.waiting.remove(key(x, z));
		if (players == null) {
			return;
		}
		ChunkPos pos = new ChunkPos(x, z);
		for (ServerPlayerEntity player : players) {
			if (!player.pendingChunkUpdates.contains(pos)) {
				player.pendingChunkUpdates.add(pos);
			}
		}
	}

	/**
	 * Loads waiting chunks, nearest to any player first, until {@code deadlineNanos}. Chunks within
	 * {@link #URGENT} of a player ignore the deadline. With {@code one} set the deadline is ignored and it
	 * stops after a single load (plus any urgent ones).
	 * Returns how many it loaded.
	 */
	public int work(ChunkPregen pregen, long deadlineNanos, boolean one) {
		if (this.waiting.isEmpty()) {
			return 0;
		}
		if (!enabled()) {
			// Switched off with chunks still waiting: load them all, as vanilla would have.
			int n = 0;
			for (Long key : new ArrayList<>(this.waiting.keySet())) {
				this.cache.loadChunk((int) (key >> 32), (int) (long) key);
				n++;
			}
			this.waiting.clear();
			return n;
		}
		int loaded = 0;
		while (true) {
			long best = Long.MIN_VALUE;
			int bestDistance = Integer.MAX_VALUE;
			for (Iterator<Map.Entry<Long, List<ServerPlayerEntity>>> it = this.waiting.entrySet().iterator(); it.hasNext(); ) {
				Map.Entry<Long, List<ServerPlayerEntity>> entry = it.next();
				entry.getValue().removeIf(player -> player.networkHandler == null || player.networkHandler.disconnected);
				long key = entry.getKey();
				int x = (int) (key >> 32);
				int z = (int) key;
				if (this.cache.isChunkLoaded(x, z)) {
					// Loaded without passing the hook: settle it now.
					it.remove();
					this.loadedWaiting(entry.getValue(), x, z);
					continue;
				}
				if (entry.getValue().isEmpty()) {
					// Every player waiting for it has left.
					it.remove();
					continue;
				}
				int distance = ChunkLoadAhead.distance(this.world, x, z);
				if (distance < bestDistance && (distance <= URGENT || pregen == null || !pregen.running(x, z))) {
					bestDistance = distance;
					best = key;
				}
			}
			if (best == Long.MIN_VALUE) {
				break;
			}
			if (bestDistance > URGENT && (one ? loaded > 0 : System.nanoTime() >= deadlineNanos)) {
				break;
			}
			this.cache.loadChunk((int) (best >> 32), (int) best);
			// The loadChunk hook settled it; if it did not, settle it here (dropping the players left their
			// client with the empty column of packet 50 for good) and do not try the same chunk forever.
			List<ServerPlayerEntity> unsettled = this.waiting.remove(best);
			if (unsettled != null) this.loadedWaiting(unsettled, (int) (best >> 32), (int) best);
			loaded++;
			if (bestDistance <= URGENT) {
				loadedUrgent++;
			} else {
				loadedByQueue++;
			}
		}
		this.prebuild(pregen);
		return loaded;
	}

	private void loadedWaiting(List<ServerPlayerEntity> players, int x, int z) {
		ChunkPos pos = new ChunkPos(x, z);
		for (ServerPlayerEntity player : players) {
			if (!player.pendingChunkUpdates.contains(pos)) {
				player.pendingChunkUpdates.add(pos);
			}
		}
	}

	/** Hands the nearest waiting chunks to the generation threads, a few at a time so the pool stays short. */
	private void prebuild(ChunkPregen pregen) {
		if (pregen == null || this.saved == null || this.waiting.isEmpty() || ChunkPregen.backlog() >= 8) {
			return;
		}
		// ponytail: a second pass over the waiting set; it is a few hundred entries at most.
		List<long[]> byDistance = new ArrayList<>(this.waiting.size());
		for (Long key : this.waiting.keySet()) {
			int x = (int) (key >> 32);
			int z = (int) (long) key;
			if (!pregen.building(x, z) && !this.saved.test(x, z)) {
				byDistance.add(new long[]{ChunkLoadAhead.distance(this.world, x, z), key});
			}
		}
		byDistance.sort((a, b) -> Long.compare(a[0], b[0]));
		int asked = 0;
		for (long[] entry : byDistance) {
			if (asked >= 8) {
				break;
			}
			if (pregen.request(this.cache, (int) (entry[1] >> 32), (int) entry[1])) {
				asked++;
			}
		}
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}
}
