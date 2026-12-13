package com.periut.retronetwork.stats.server;

/** Duration and rate of the dedicated server's last 20 ticks; written by the tick thread, read by any. */
public final class ServerTickStats {

	private ServerTickStats() {}

	private static final int N = 20;
	private static final long[] START = new long[N];
	private static final long[] DURATION = new long[N];
	private static int index, count;
	private static long tickStart;

	public static volatile float avgMspt, maxMspt, tps = 20.0F;

	public static void tickStart() {
		tickStart = System.nanoTime();
	}

	public static void tickEnd() {
		long now = System.nanoTime();
		START[index] = tickStart;
		DURATION[index] = now - tickStart;
		index = (index + 1) % N;
		if (count < N) count++;
		long sum = 0, max = 0;
		for (int i = 0; i < count; i++) {
			sum += DURATION[i];
			max = Math.max(max, DURATION[i]);
		}
		avgMspt = sum / (float) count / 1.0e6F;
		maxMspt = max / 1.0e6F;
		if (count > 1) {
			long oldest = START[count < N ? 0 : index];
			long newest = START[(index - 1 + N) % N];
			if (newest > oldest) tps = Math.min(20.0F, (count - 1) * 1.0e9F / (newest - oldest));
		}
	}
}
