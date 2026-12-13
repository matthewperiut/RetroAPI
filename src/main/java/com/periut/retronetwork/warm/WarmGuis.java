package com.periut.retronetwork.warm;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.entity.BlockEntity;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which RetroAPI screen each block entity class opens, learned on a dedicated server from {@code RetroGuis.openGUI}
 * and kept in {@code config/retronetwork-warm-guis.txt}.
 */
public final class WarmGuis {

	private WarmGuis() {}

	private static final Map<String, String> GUIS = new ConcurrentHashMap<>();
	private static Path file;

	public static String get(BlockEntity be) {
		return GUIS.getOrDefault(be.getClass().getName(), "");
	}

	public static void learn(Object inventory, String guiId) {
		if (!(inventory instanceof BlockEntity be) || FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER) return;
		if (guiId.equals(GUIS.put(be.getClass().getName(), guiId))) return;
		save();
	}

	public static void load() {
		file = FabricLoader.getInstance().getConfigDir().resolve("retronetwork-warm-guis.txt");
		try {
			if (Files.exists(file)) {
				for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
					int eq = line.indexOf('=');
					if (eq > 0 && !line.startsWith("#")) GUIS.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
				}
			}
		} catch (IOException e) {
			RetroWarm.LOGGER.warn("[RWARM] could not read " + file, e);
		}
	}

	private static void save() {
		if (file == null) return;
		StringBuilder b = new StringBuilder("# RetroNetwork warm inventories: block entity class = screen id, learned when one opens\n");
		new TreeMap<>(GUIS).forEach((k, v) -> b.append(k).append('=').append(v).append('\n'));
		try {
			Files.writeString(file, b.toString(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			RetroWarm.LOGGER.warn("[RWARM] could not write " + file, e);
		}
	}
}
