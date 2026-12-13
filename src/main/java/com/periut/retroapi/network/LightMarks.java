package com.periut.retroapi.network;

/**
 * Whether the current thread is inside {@code World.setLight}, whose listener call is what marks a block dirty
 * when only its light changed. Lets the server tell a chunk region resent for light alone from one with block
 * changes (see {@code ChunkMapBlockEntitySyncMixin}). Per thread: light may be updated off the server thread.
 */
public final class LightMarks {
	private LightMarks() {}

	private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

	public static void enter() {
		DEPTH.get()[0]++;
	}

	public static void exit() {
		DEPTH.get()[0]--;
	}

	public static boolean inLight() {
		return DEPTH.get()[0] > 0;
	}
}
