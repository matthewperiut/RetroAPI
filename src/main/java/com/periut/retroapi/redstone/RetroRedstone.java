package com.periut.retroapi.redstone;

import java.util.concurrent.atomic.AtomicLong;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/**
 * Exact cross-tick caching of {@code World.isPowered}, for block entities that poll their redstone input every tick.
 *
 * <p>Every chunk carries a change stamp, a value from one global clock, taken when the chunk is created and again
 * whenever anything that redstone reads may have changed in it:
 * <ul>
 * <li>a block or meta write, by any route that reaches {@code Chunk.setBlock}/{@code setBlockMeta} (world writes,
 * world generation, pistons, explosions, RetroAPI's extended blocks and states: the stamp is taken after the write,
 * outside every other mod's injection into those methods);</li>
 * <li>a neighbour notification ({@code World.notifyNeighbors}) from a position in the chunk: block entities whose
 * redstone output lives in their own fields (RedPower, ComputerCraft, BuildCraft gates) announce a change that way,
 * as vanilla dust, repeaters and doors require;</li>
 * <li>{@link #markChanged}, for mods that notify blocks some other way (RedPower's wire and gate updates).</li>
 * </ul>
 *
 * <p>{@code isPowered} at a position reads blocks up to four away horizontally (a solid neighbour's strong power
 * from dust whose shape depends on its own neighbours), so the cache key is the newest stamp of the up to four
 * chunks covering that box. Any change in any of them makes a newer stamp than the cached one, and a chunk that
 * was unloaded and loaded again is a new object with a newer stamp; so a cached answer is returned only when
 * nothing it could depend on has changed. Unlike invalidation by neighbour updates, it also sees a repeater or torch
 * two blocks away powering the block next to the machine, which notifies only the blocks next to itself.
 *
 * <p>Not cached (plain {@code isPowered}): client worlds, positions within 4 of the world's bottom or top, boxes
 * touching an unloaded chunk, StationAPI (its flattened chunks write blocks without {@code Chunk.setBlock}), and
 * everything when {@code -Dretroapi.redstoneCache=false}.
 */
public final class RetroRedstone {
	private RetroRedstone() {
	}

	private static final AtomicLong CLOCK = new AtomicLong();

	/** Off with {@code -Dretroapi.redstoneCache=false}; always off under StationAPI. */
	public static final boolean ENABLED = !"false".equals(System.getProperty("retroapi.redstoneCache"))
		&& !FabricLoader.getInstance().isModLoaded("stationapi");

	/**
	 * {@code -Dretroapi.redstoneCache=verify}: also read the world on every cached answer and log any difference
	 * (a check for the cache's exactness, not for play).
	 */
	private static final boolean VERIFY = "verify".equals(System.getProperty("retroapi.redstoneCache"));
	private static long verified, mismatches;

	private static boolean verify(World world, int x, int y, int z, boolean strong, boolean cached) {
		boolean live = strong ? world.isStrongPowered(x, y, z) : world.isPowered(x, y, z);
		verified++;
		if (live != cached && mismatches++ < 20) {
			com.periut.retroapi.RetroAPI.LOGGER.warn("RetroRedstone cache mismatch at {},{},{} strong={}: cached {} live {}",
				x, y, z, strong, cached, live);
		}
		if ((verified & 0xFFFF) == 0) {
			com.periut.retroapi.RetroAPI.LOGGER.info("RetroRedstone verify: {} cached answers checked, {} mismatches", verified, mismatches);
		}
		return live;
	}

	/** Horizontal reach of {@code World.isPowered}'s reads, in blocks. */
	private static final int REACH = 4;

	/** Internal: the next value of the global change clock. */
	public static long nextStamp() {
		return CLOCK.incrementAndGet();
	}

	/**
	 * Records that redstone at block (x, z) may read differently now, for a mod that changes a block entity's power
	 * output and then notifies its neighbours without {@code World.notifyNeighbors}. Cheap; does nothing for an
	 * unloaded chunk (it gets a fresh stamp when it loads).
	 */
	public static void markChanged(World world, int x, int z) {
		if (ENABLED && world.isPosLoaded(x, 64, z)) {
			((ChunkChangeStamp) world.getChunk(x >> 4, z >> 4)).retroapi$bumpChangeStamp();
		}
	}

	/** The newest change stamp of the chunks redstone at (x, z) reads, or -1 when one of them is not loaded. */
	static long stampAround(World world, int x, int z) {
		int cx0 = (x - REACH) >> 4, cx1 = (x + REACH) >> 4, cz0 = (z - REACH) >> 4, cz1 = (z + REACH) >> 4;
		long max = 0L;
		for (int cx = cx0; cx <= cx1; cx++) {
			for (int cz = cz0; cz <= cz1; cz++) {
				if (!world.isPosLoaded(cx << 4, 64, cz << 4)) {
					return -1L;
				}
				Chunk chunk = world.getChunk(cx, cz);
				long s = ((ChunkChangeStamp) chunk).retroapi$changeStamp();
				if (s > max) {
					max = s;
				}
			}
		}
		return max;
	}

	/**
	 * One block entity's cached {@code World.isPowered} and {@code World.isStrongPowered}. Keep one per polled
	 * position (a field of the block entity) and call these instead of the world's: same answers, computed again only
	 * after something around the position changed.
	 */
	public static final class PowerCache {
		private World world;
		private int x, y, z;
		private long poweredStamp = -1L, strongStamp = -1L;
		private boolean powered, strong;

		public boolean isPowered(World world, int x, int y, int z) {
			long s = this.validStamp(world, x, y, z);
			if (s < 0L) {
				return world.isPowered(x, y, z);
			}
			if (s != this.poweredStamp) {
				// The stamp is taken before reading: a change made while reading leaves a newer stamp, so the next
				// call reads again.
				this.powered = world.isPowered(x, y, z);
				this.poweredStamp = s;
			} else if (VERIFY) {
				return verify(world, x, y, z, false, this.powered);
			}
			return this.powered;
		}

		public boolean isStrongPowered(World world, int x, int y, int z) {
			long s = this.validStamp(world, x, y, z);
			if (s < 0L) {
				return world.isStrongPowered(x, y, z);
			}
			if (s != this.strongStamp) {
				this.strong = world.isStrongPowered(x, y, z);
				this.strongStamp = s;
			} else if (VERIFY) {
				return verify(world, x, y, z, true, this.strong);
			}
			return this.strong;
		}

		/** The current stamp for the position, or -1 when it cannot be cached (both cached values then drop). */
		private long validStamp(World world, int x, int y, int z) {
			long s = !ENABLED || world.isRemote || y < REACH || y >= 128 - REACH ? -1L : stampAround(world, x, z);
			if (s < 0L || world != this.world || x != this.x || y != this.y || z != this.z) {
				this.world = world;
				this.x = x;
				this.y = y;
				this.z = z;
				this.poweredStamp = -1L;
				this.strongStamp = -1L;
			}
			return s;
		}
	}
}
