package com.periut.retronetwork.debug;

import com.periut.retronetwork.RetroNetwork;

/**
 * Client main-thread cost of applying server packets, by packet id, logged once a second while the
 * "Packet Timing Log" is on: {@code [RNET] APPLY 1.0s: n=3400 41.2ms left=812 | 51:120x 30.1ms 53:2400x 3.2ms ...}.
 * {@code left} is the read-queue length at the end of the second, i.e. the backlog everything new waits behind.
 */
public final class ApplyStats {

	private ApplyStats() {}

	private static final long[] nanos = new long[256];
	private static final int[] count = new int[256];
	private static long windowStart;
	private static int maxLeft;

	public static void add(int id, long took) {
		nanos[id & 0xFF] += took;
		count[id & 0xFF]++;
	}

	/** After each drain; {@code left} = packets still queued. */
	public static void after(int left) {
		if (left > maxLeft) maxLeft = left;
		long now = System.nanoTime();
		if (windowStart == 0) windowStart = now;
		if (now - windowStart < 1_000_000_000L) return;
		int n = 0;
		long total = 0;
		StringBuilder top = new StringBuilder();
		for (int i = 0; i < 256; i++) {
			n += count[i];
			total += nanos[i];
		}
		for (int k = 0; k < 6; k++) {
			int best = -1;
			for (int i = 0; i < 256; i++) if (count[i] > 0 && (best < 0 || nanos[i] > nanos[best])) best = i;
			if (best < 0) break;
			top.append(String.format(" %d:%dx %.1fms", best, count[best], nanos[best] / 1e6));
			count[best] = -count[best];
		}
		RetroNetwork.LOGGER.info(String.format("[RNET] APPLY %.1fs: n=%d %.1fms maxLeft=%d left=%d resets<=%d |%s",
			(now - windowStart) / 1e9, n, total / 1e6, maxLeft, left, com.periut.retronetwork.client.CursorLinkedList.maxSeen, top));
		com.periut.retronetwork.client.CursorLinkedList.maxSeen = 0;
		java.util.Arrays.fill(nanos, 0);
		java.util.Arrays.fill(count, 0);
		maxLeft = 0;
		windowStart = now;
	}
}
