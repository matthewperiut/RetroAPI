package com.periut.retrotweaks.feature.sound;

import java.io.FileOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Map;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import paulscode.sound.Source;

/**
 * Sound engine trace, on with {@code -Dretrotweaks.soundLog=true}: every source start, every channel
 * steal (a new sound cutting a playing one because all channels are busy) and every source-name reuse
 * (a new sound replacing a still-playing one of the same name), written to {@code logs/retrotweaks-sound.log}.
 * Runs on paulscode's command thread.
 */
@Environment(EnvType.CLIENT)
public final class SoundDiag {
	public static final boolean ENABLED = Boolean.getBoolean("retrotweaks.soundLog");
	private static final long T0 = System.nanoTime();
	private static PrintStream out;

	private SoundDiag() {
	}

	private static synchronized PrintStream out() {
		if (out == null) {
			try {
				new java.io.File("logs").mkdirs();
				out = new PrintStream(new FileOutputStream("logs/retrotweaks-sound.log"), true);
			} catch (Exception e) {
				out = System.out;
			}
		}
		return out;
	}

	public static synchronized void log(String line) {
		out().println((System.nanoTime() - T0) / 1_000_000L + " " + line);
	}

	public static String describe(Source s) {
		if (s == null) {
			return "-";
		}
		String file = s.filenameURL == null ? "?" : s.filenameURL.getFilename();
		return s.sourcename + ":" + file;
	}

	/** Slots in the channel list whose named source is currently playing. */
	@SuppressWarnings("rawtypes")
	public static int busy(String[] names, List channels, Map sourceMap) {
		int busy = 0;
		int n = Math.min(names.length, channels.size());
		for (int i = 0; i < n; i++) {
			Object s = names[i] == null ? null : sourceMap.get(names[i]);
			if (s instanceof Source src && src.playing()) {
				busy++;
			}
		}
		return busy;
	}
}
