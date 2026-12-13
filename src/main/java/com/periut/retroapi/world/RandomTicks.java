package com.periut.retroapi.world;

import java.util.function.BooleanSupplier;

/**
 * Random-tick plumbing shared by RetroAPI's world mixins.
 *
 * <p><b>Section skip.</b> Vanilla random-ticks a fixed number of positions per active chunk each tick
 * (80, scaled by the {@code randomTickSpeed} rule), reading every pick from the chunk's 32 KB block
 * array. With {@link #skipEmptySections} on, the same picks are made from the same generator, but a
 * pick that lands in a 16-block layer holding no random-ticking block is dropped without the read. A
 * pick that lands on a random-ticking block ticks it exactly as before, so every block keeps its rate;
 * what is saved is the cache miss, which on a loaded server was a third of the tick.
 */
public final class RandomTicks {
	private RandomTicks() {}

	/** Whether the section skip runs; RetroTweaks points this at its "Random Tick Sections" option. */
	public static volatile BooleanSupplier skipEmptySections = () -> true;

	/** Implemented on {@code Chunk}. */
	public interface Sections {
		/** Random-ticking blocks per 16-block layer (index {@code y >> 4}), counted on demand; the array is live. */
		short[] retroapi$tickSections();
	}

	/** Implemented on {@code World}. */
	public interface PerChunk {
		/** Positions random-ticked per chunk this tick: 80 scaled by {@code randomTickSpeed}. */
		int retroapi$randomTicksPerChunk();
	}
}
