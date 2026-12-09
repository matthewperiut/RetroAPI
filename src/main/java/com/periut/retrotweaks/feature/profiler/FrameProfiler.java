package com.periut.retrotweaks.feature.profiler;

import com.periut.retrotweaks.RetroTweaks;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.Arrays;

/**
 * Says where a slow frame went. Off unless "Hitch Log" is on (or a bench run turns it on).
 *
 * <p>Each {@link Section} is timed inclusively on the main thread, so nested ones overlap: a chunk loaded
 * while building a mesh counts in both. A frame runs from one buffer swap to the next. Any frame over
 * the threshold is logged with every section that took part, which is the whole point: "it hitches" turns
 * into "38 ms, of which 31 saving chunks".
 */
public final class FrameProfiler {

	private FrameProfiler() {}

	public enum Section {
		TICK, ENTITIES, WORLD_TICK, SPAWNING, SCHEDULED, CHUNK_TICKS, CHUNK_LOAD, DISK_READ, TERRAIN, DECORATE, SAVE, LIGHT, RENDER, MESH, SWAP
	}

	private static final Section[] SECTIONS = Section.values();

	public static boolean enabled;
	/** Frames at least this long are logged. */
	public static double thresholdMillis = 25.0;

	private static final long[] nanos = new long[SECTIONS.length];
	private static final int[] calls = new int[SECTIONS.length];
	private static final int[] depth = new int[SECTIONS.length];
	private static final long[] started = new long[SECTIONS.length];
	private static long frameStart;
	private static long gcMillis = gcTotal();

	// Whole-run statistics, for summary().
	private static float[] frames = new float[1 << 16];
	private static int frameCount;
	private static final double[] totalMillis = new double[SECTIONS.length];
	private static final double[] hitchMillis = new double[SECTIONS.length];
	private static double hitchGc;
	private static double hitchTotal;

	/** Bench only: attribute chunk-load time to whoever asked for the chunk. */
	public static boolean traceLoads;
	private static final java.util.Map<String, double[]> loadCallers = new java.util.HashMap<>();
	private static String loadCaller;

	public static void begin(Section section) {
		if (enabled && depth[section.ordinal()]++ == 0) {
			started[section.ordinal()] = System.nanoTime();
			if (traceLoads && section == Section.CHUNK_LOAD) {
				loadCaller = StackWalker.getInstance().walk(frames -> frames
					.map(f -> f.getClassName().substring(f.getClassName().lastIndexOf('.') + 1) + "." + f.getMethodName())
					.filter(n -> !n.contains("$") && !n.startsWith("FrameProfiler") && !n.startsWith("ChunkCache.loadChunk"))
					.limit(5).collect(java.util.stream.Collectors.joining(" < ")));
			}
		}
	}

	public static String loadCallers() {
		StringBuilder out = new StringBuilder();
		loadCallers.entrySet().stream().sorted((a, b) -> Double.compare(b.getValue()[0], a.getValue()[0])).limit(12)
			.forEach(e -> out.append(String.format("%n  %7.0f ms x%-5.0f %s", e.getValue()[0], e.getValue()[1], e.getKey())));
		loadCallers.clear();
		return out.toString();
	}

	public static void end(Section section) {
		int i = section.ordinal();
		if (enabled && depth[i] > 0 && --depth[i] == 0) {
			long took = System.nanoTime() - started[i];
			nanos[i] += took;
			calls[i]++;
			if (traceLoads && section == Section.CHUNK_LOAD) {
				double[] sum = loadCallers.computeIfAbsent(loadCaller, k -> new double[2]);
				sum[0] += took / 1e6;
				sum[1]++;
			}
		}
	}

	/** Call once per frame, after the buffer swap. */
	public static void frame() {
		if (!enabled) {
			frameStart = 0;
			return;
		}
		long now = System.nanoTime();
		long gcNow = gcTotal();
		if (frameStart != 0) {
			double millis = (now - frameStart) / 1e6;
			double gc = gcNow - gcMillis;
			if (frameCount == frames.length) {
				frames = Arrays.copyOf(frames, frames.length * 2);
			}
			frames[frameCount++] = (float) millis;
			boolean hitch = millis >= thresholdMillis;
			StringBuilder line = hitch ? new StringBuilder(String.format("hitch %.1f ms:", millis)) : null;
			for (int i = 0; i < SECTIONS.length; i++) {
				double ms = nanos[i] / 1e6;
				totalMillis[i] += ms;
				if (hitch) {
					hitchMillis[i] += ms;
					if (ms >= 1.0) {
						line.append(String.format(" %s %.1f(x%d)", SECTIONS[i], ms, calls[i]));
					}
				}
			}
			if (hitch) {
				hitchTotal += millis;
				hitchGc += gc;
				if (gc > 0) {
					line.append(String.format(" GC %.0f", gc));
				}
				RetroTweaks.LOGGER.info(line.toString());
			}
		}
		Arrays.fill(nanos, 0);
		Arrays.fill(calls, 0);
		gcMillis = gcNow;
		frameStart = now;
	}

	/** Frame-time percentiles and where the time went, over everything since the last call. */
	public static String summary() {
		if (frameCount == 0) {
			return "no frames";
		}
		float[] sorted = Arrays.copyOf(frames, frameCount);
		Arrays.sort(sorted);
		double sum = 0;
		int over25 = 0, over50 = 0, over100 = 0;
		for (float f : sorted) {
			sum += f;
			if (f >= 25) over25++;
			if (f >= 50) over50++;
			if (f >= 100) over100++;
		}
		StringBuilder out = new StringBuilder(String.format(
			"frames=%d seconds=%.1f avgFps=%.0f | ms p50=%.1f p95=%.1f p99=%.1f p99.9=%.1f max=%.1f | hitches >=25ms:%d >=50ms:%d >=100ms:%d",
			frameCount, sum / 1000, frameCount / (sum / 1000), sorted[frameCount / 2], sorted[(int) (frameCount * 0.95)],
			sorted[(int) (frameCount * 0.99)], sorted[(int) (frameCount * 0.999)], sorted[frameCount - 1], over25, over50, over100));
		out.append(String.format("%n  share of all time / of hitch-frame time (%.0f ms in hitches, GC %.0f ms):", hitchTotal, hitchGc));
		for (int i = 0; i < SECTIONS.length; i++) {
			out.append(String.format("%n  %-10s %5.1f%% / %5.1f%%", SECTIONS[i], 100 * totalMillis[i] / sum,
				hitchTotal == 0 ? 0 : 100 * hitchMillis[i] / hitchTotal));
		}
		frameCount = 0;
		Arrays.fill(totalMillis, 0);
		Arrays.fill(hitchMillis, 0);
		hitchTotal = 0;
		hitchGc = 0;
		return out.toString();
	}

	private static long gcTotal() {
		long total = 0;
		for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
			total += Math.max(0, bean.getCollectionTime());
		}
		return total;
	}
}
