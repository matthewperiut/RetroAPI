package com.periut.retroapi.network;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Join timeline, inert unless {@code -Dretroapi.joinLog=true}: each stage of a multiplayer join is
 * logged as {@code [join] <who> +<ms since start> <stage>}. Client: start = the connect screen opens.
 * Server: start = the login handshake packet arrives.
 */
public final class JoinTiming {
	public static final boolean ENABLED = Boolean.getBoolean("retroapi.joinLog") || System.getProperty("retroapi.joinBench") != null;
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI/Join");
	private static final Map<String, Long> STARTS = new ConcurrentHashMap<>();

	private JoinTiming() {}

	public static void start(String who) {
		if (!ENABLED) return;
		STARTS.put(who, System.nanoTime());
		LOGGER.info("[join] {} +0.0 start", who);
	}

	public static void restart(String from, String to) {
		if (!ENABLED) return;
		Long t = STARTS.remove(from);
		if (t != null) STARTS.put(to, t);
	}

	public static void mark(String who, String stage) {
		if (!ENABLED) return;
		Long t = STARTS.get(who);
		if (t == null) return;
		LOGGER.info("[join] {} +{} {}", who, String.format("%.1f", (System.nanoTime() - t) / 1e6), stage);
	}

	/** Logs how long {@code task} took, as its own line. */
	public static void timed(String who, String stage, Runnable task) {
		if (!ENABLED) {
			task.run();
			return;
		}
		long t = System.nanoTime();
		try {
			task.run();
		} finally {
			mark(who, stage + " (took " + String.format("%.1f", (System.nanoTime() - t) / 1e6) + " ms)");
		}
	}

	public static void end(String who, String stage) {
		mark(who, stage);
		if (ENABLED) STARTS.remove(who);
	}
}
