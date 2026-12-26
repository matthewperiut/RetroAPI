package com.periut.retrotweaks.feature.threading;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSource;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Loads the chunks a player is heading for before anything asks for them, a few per tick. One per chunk
 * cache, main thread only.
 *
 * <p>Vanilla loads a chunk the moment something touches it, which is whole rows at once as the player
 * crosses a chunk border, and decorates each in the same call. Here the same vanilla load, terrain,
 * decoration and all, is done early: every tick the nearest missing chunk within the view distance plus
 * {@link #MARGIN} is loaded, until the time budget is spent. By the time the renderer or the game reaches
 * a chunk it is already there and already decorated, because its neighbours are too.
 *
 * <p>Nothing is ever exposed half done: this only moves <em>when</em> a complete vanilla load happens.
 * If the player outruns it, whatever needs a chunk loads it on the spot exactly as before.
 */
public final class ChunkLoadAhead {

	/** Chunks beyond the view distance to keep loaded, so the outermost visible ring has its neighbours. */
	private static final int MARGIN = 2;
	/** A chunk loaded here is released once every player is this much further away than it was loaded for. */
	private static final int SLACK = 3;

	/**
	 * How far players see, in chunks. Set by whichever side is running: the render distance on a client,
	 * {@code view-distance} on a server. Never below vanilla's own nine-chunk ticking radius.
	 */
	public static int viewChunks = 10;

	/** What this loaded and has not released. Lets a server unload chunks no player's view ever covered. */
	private final Set<Long> mine = new HashSet<>();
	private int ticks;

	/**
	 * @param release asked to unload a chunk this loaded that every player has left behind; a cache that
	 *                never unloads (singleplayer's) passes a no-op
	 */
	public void tick(World world, ChunkSource cache, ChunkPregen pregen, int budgetMillis, BiConsumer<Integer, Integer> release) {
		int radius = Math.max(9, viewChunks) + MARGIN;
		long deadline = System.nanoTime() + budgetMillis * 1_000_000L;
		do {
			long next = this.nearestMissing(world, cache, pregen, radius);
			if (next == NONE) {
				break;
			}
			cache.loadChunk((int) (next >> 32), (int) next);
			this.mine.add(next);
		} while (System.nanoTime() < deadline);

		// Also with no player here: nobody else hands back what the last one to leave had loaded ahead.
		if (++this.ticks % 100 == 0) {
			for (Iterator<Long> it = this.mine.iterator(); it.hasNext(); ) {
				long key = it.next();
				int x = (int) (key >> 32);
				int z = (int) key;
				if (distance(world, x, z) > radius + SLACK) {
					it.remove();
					release.accept(x, z);
				}
			}
		}
	}

	/**
	 * Server: whether to refuse vanilla's request to unload a chunk a player has just walked out of view
	 * of. Still inside the load-ahead radius, it would only be read back from disk next tick; it is kept
	 * and released with the rest once the player is properly gone.
	 */
	public boolean keep(World world, int x, int z) {
		if (distance(world, x, z) > Math.max(9, viewChunks) + MARGIN) {
			return false;
		}
		this.mine.add(key(x, z));
		return true;
	}

	private static final long NONE = Long.MIN_VALUE;

	/**
	 * The unloaded chunk closest to any player, skipping those whose terrain a generation thread is still
	 * building: loading one of those now would mean building it again here.
	 *
	 * <p>ponytail: a full square scan per player per tick, a couple of thousand map lookups at the
	 * longest view distance. Remember the last complete ring per player if it ever shows in a profile.
	 */
	private long nearestMissing(World world, ChunkSource cache, ChunkPregen pregen, int radius) {
		long best = NONE;
		int bestDistance = Integer.MAX_VALUE;
		for (Object entry : world.players) {
			PlayerEntity player = (PlayerEntity) entry;
			int px = MathHelper.floor(player.x) >> 4;
			int pz = MathHelper.floor(player.z) >> 4;
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					int distance = Math.max(Math.abs(dx), Math.abs(dz));
					if (distance < bestDistance && !cache.isChunkLoaded(px + dx, pz + dz)
						&& (pregen == null || !pregen.building(px + dx, pz + dz))) {
						bestDistance = distance;
						best = key(px + dx, pz + dz);
					}
				}
			}
		}
		return best;
	}

	/** Chunks to the nearest player, or a huge number when there is none. */
	/** Chunks farther than this from every player are fair game for "Unload Far Chunks". */
	public static int unloadDistance() {
		return Math.max(9, viewChunks) + MARGIN + SLACK;
	}

	public static int distance(World world, int x, int z) {
		int nearest = Integer.MAX_VALUE;
		for (Object entry : world.players) {
			PlayerEntity player = (PlayerEntity) entry;
			nearest = Math.min(nearest, Math.max(Math.abs((MathHelper.floor(player.x) >> 4) - x), Math.abs((MathHelper.floor(player.z) >> 4) - z)));
		}
		return nearest;
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}
}
