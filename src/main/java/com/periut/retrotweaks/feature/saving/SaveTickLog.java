package com.periut.retrotweaks.feature.saving;

import com.periut.retrotweaks.RetroTweaks;

/**
 * {@code -Dretrotweaks.saveLog}: per 200 server ticks, how much main-thread time went to saving in the
 * worst tick, and the slowest tick that did save work against the slowest that did not.
 */
public final class SaveTickLog {
	private SaveTickLog() {}

	private static int depth;
	private static long openedAt;
	private static long tickSaveNanos;
	/** The share of {@link #tickSaveNanos} that is the periodic autosave (not unload saves). */
	private static long tickAutosaveNanos;

	private static long tickStart;
	private static int ticks, saveTicks;
	private static long maxSave, maxSaveTick, maxOther, sumSave;

	private static String label;

	/** Brackets save work on the main thread; nested brackets count once. */
	public static void begin(String what) {
		if (depth++ == 0) {
			openedAt = System.nanoTime();
			label = what;
		}
	}

	public static void end() {
		if (--depth == 0) {
			long took = System.nanoTime() - openedAt;
			if (took < 20_000L && "commit".equals(label)) {
				return; // nothing was due
			}
			tickSaveNanos += took;
			if (!"chunk save".equals(label)) {
				tickAutosaveNanos += took;
			}
			if (took > 10_000_000L) {
				RetroTweaks.LOGGER.info("[savetick] slow save work: {} {} ms", label, String.format("%.1f", took / 1e6));
			}
		}
	}

	public static void tickStart() {
		tickSaveNanos = 0L;
		tickAutosaveNanos = 0L;
		tickStart = System.nanoTime();
	}

	/** Set when a periodic autosave starts this tick. */
	public static boolean autosaveStart;

	private static java.io.PrintWriter csv;
	private static long tickNumber;

	static {
		String file = System.getProperty("retrotweaks.saveLog.file");
		if (file != null) {
			try {
				csv = new java.io.PrintWriter(new java.io.BufferedWriter(new java.io.FileWriter(file)), false);
				csv.println("tick,ms,save_ms,autosave,autosave_ms");
				Runtime.getRuntime().addShutdownHook(new Thread(() -> csv.flush()));
			} catch (java.io.IOException e) {
				RetroTweaks.LOGGER.warn("saveLog.file", e);
			}
		}
	}

	public static void tickEnd() {
		long took = System.nanoTime() - tickStart;
		if (csv != null) {
			csv.printf("%d,%.2f,%.2f,%d,%.2f%n", tickNumber++, took / 1e6, tickSaveNanos / 1e6, autosaveStart ? 1 : 0, tickAutosaveNanos / 1e6);
			if ((tickNumber & 255) == 0) csv.flush();
		}
		autosaveStart = false;
		if (tickSaveNanos > 0L) {
			saveTicks++;
			sumSave += tickSaveNanos;
			maxSave = Math.max(maxSave, tickSaveNanos);
			maxSaveTick = Math.max(maxSaveTick, took);
		} else {
			maxOther = Math.max(maxOther, took);
		}
		if (++ticks >= 200) {
			RetroTweaks.LOGGER.info("[savetick] 200 ticks: {} with save work: save time per tick max {} ms avg {} ms; those ticks max {} ms; other ticks max {} ms",
				saveTicks, String.format("%.2f", maxSave / 1e6), saveTicks == 0 ? "-" : String.format("%.2f", sumSave / 1e6 / saveTicks),
				String.format("%.1f", maxSaveTick / 1e6), String.format("%.1f", maxOther / 1e6));
			ticks = saveTicks = 0;
			maxSave = maxSaveTick = maxOther = sumSave = 0L;
		}
	}
}
