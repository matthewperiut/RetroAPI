package com.periut.retroapi.storage;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;
import java.util.TreeMap;

/**
 * Bookkeeping for world content whose mod is not installed this session (blocks, items, entities, block
 * entities, item data components). Such content is never dropped: the sidecars and stacks keep it verbatim
 * and it comes back when the mod returns.
 *
 * <p>A world built with a mod that has since been removed can hold tens of thousands of its blocks, so
 * logging each one floods the log and stalls chunk loading. This logs once per mod (id namespace) per
 * category per session and counts the rest; {@link #logSummary} prints the counts when a world closes.
 */
public final class MissingContent {
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI/MissingContent");

	public enum Category {
		BLOCK("block"), ITEM("item"), ENTITY("entity"), BLOCK_ENTITY("block entity"), COMPONENT("item component");

		final String label;

		Category(String label) {
			this.label = label;
		}
	}

	/** "category|namespace" -> occurrences since the last summary. Insertion of a key is what logs. */
	private static final Map<String, long[]> COUNTS = new TreeMap<>();
	/** Keys already logged this session (survives summaries, so a mod is named once per session). */
	private static final java.util.Set<String> LOGGED = new java.util.HashSet<>();

	private MissingContent() {
	}

	/** Notes one occurrence of {@code id} (a {@code namespace:path} string) whose mod is missing. */
	public static void report(Category category, String id) {
		String ns = namespace(id);
		String key = category.label + "|" + ns;
		boolean first;
		synchronized (COUNTS) {
			COUNTS.computeIfAbsent(key, k -> new long[1])[0]++;
			first = LOGGED.add(key);
		}
		if (first) {
			LOGGER.warn("Mod '{}' is not installed: its {} data (first seen: {}) is kept unchanged and will come "
				+ "back when the mod is re-added. Further occurrences are counted, not logged.", ns, category.label, id);
		}
	}

	/** Logs (and resets) the occurrence counts gathered since the last summary. Called when a world closes. */
	public static void logSummary() {
		Map<String, long[]> snapshot;
		synchronized (COUNTS) {
			if (COUNTS.isEmpty()) {
				return;
			}
			snapshot = new TreeMap<>(COUNTS);
			COUNTS.clear();
		}
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<String, long[]> e : snapshot.entrySet()) {
			String[] parts = e.getKey().split("\\|", 2);
			if (sb.length() > 0) {
				sb.append(", ");
			}
			sb.append(parts[1]).append(": ").append(e.getValue()[0]).append(' ').append(parts[0]);
		}
		LOGGER.info("Kept data of missing mods this world: {}", sb);
	}

	/** Test hook: occurrences counted for a category/namespace since the last summary. */
	public static long count(Category category, String namespace) {
		synchronized (COUNTS) {
			long[] c = COUNTS.get(category.label + "|" + namespace);
			return c == null ? 0 : c[0];
		}
	}

	static String namespace(String id) {
		if (id == null || id.isEmpty()) {
			return "<unnamed>";
		}
		int colon = id.indexOf(':');
		return colon > 0 ? id.substring(0, colon) : id;
	}
}
