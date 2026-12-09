package com.periut.retrotweaks.feature.threading;

/**
 * Lets the singleplayer frame loop run {@code World.tick} in two frames instead of one: everything but
 * the per-chunk random ticks, then those. Implemented on {@code World} by mixin.
 */
public interface TickParts {

	/** While on, {@code World.tick} leaves its chunk ticks owed instead of running them. */
	void retrotweaks$splitTick(boolean on);

	/** Runs the chunk ticks a split tick left owed, if any. Returns whether it did. */
	boolean retrotweaks$payChunkTicks();

	/** Implemented on the singleplayer chunk cache: loads one chunk of "Chunk Load-Ahead" outside the tick. */
	interface LoadAhead {
		void retrotweaks$loadAheadFrame();
	}
}
