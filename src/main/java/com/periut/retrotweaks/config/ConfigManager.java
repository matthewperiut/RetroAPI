package com.periut.retrotweaks.config;

import com.periut.retroapi.config.ConfigTree;
import com.periut.retroapi.config.RetroConfig;
import com.periut.retroapi.config.RetroConfigs;
import com.periut.retrotweaks.RetroTweaks;
import com.periut.retrotweaks.compat.UniTweaksBridge;
import com.periut.retrotweaks.feature.hud.HudLayout;
import com.periut.retrotweaks.feature.recipe.RecipeTweaks;
import com.periut.retrotweaks.feature.recipe.StackSizes;

/**
 * The tweaks half's own config, registered through the same API any other mod uses: one call to
 * {@link RetroConfigs#register} plus the handful of lookups the rest of the mod asks for by name.
 * {@link RetroConfig} does the reflection, JSON and stand-down work.
 */
public final class ConfigManager {

	private ConfigManager() {}

	private static RetroConfig config;

	/** The registered config, or null before {@link #load()}. */
	public static RetroConfig config() {
		return config;
	}

	public static ConfigTree.Category tree() {
		if (config == null) throw new IllegalStateException("Config accessed before RetroTweaks initialised");
		return config.tree();
	}

	/**
	 * The value the PLAYER chose for a boolean, ignoring any stand-down suppression - see
	 * {@link RetroConfig#chosenBoolean}. For the two paths a UniTweaks stand-down is not aimed at (the
	 * StationAPI item-colour provider and the flat-sprite tints), which must keep working while the
	 * plain field reads false.
	 */
	public static boolean chosenBoolean(String dottedPath, boolean fallback) {
		return config == null ? fallback : config.chosenBoolean(dottedPath, fallback);
	}

	/**
	 * The "HUD Positions" section ({@link Config.HudPositions}), found by its stable key path (the
	 * tree is built by reflection, so nothing else names its nodes). ConfigScreen uses it to recognise
	 * the page, and its six element subsections, the live HUD preview belongs on.
	 */
	public static ConfigTree.Category hudPositionsNode() {
		return ConfigTree.find(tree(), "hud", "positions");
	}

	/** The top-level "Graphics" section ({@link Config.Graphics}); see {@link #hudPositionsNode()}. */
	public static ConfigTree.Category graphicsNode() {
		return ConfigTree.find(tree(), "graphics");
	}

	/** The top-level "Scoring" section ({@link Config.Scoring}), the page that gets the WAYS viewer row. */
	public static ConfigTree.Category scoringNode() {
		return ConfigTree.find(tree(), "scoring");
	}

	public static void load() {
		// The delegation hook the API asks for: an option UniTweaks owns is still editable here,
		// because the bridge hands the player's value on to it. See ConfigTree.install.
		ConfigTree.install(UniTweaksBridge::isDelegated);

		migrateRenamedKeys();
		migrateMovedKeys();
		migrateNetworkingFiles();
		config = RetroConfigs.register(RetroTweaks.MOD_ID, "RetroTweaks", Config.ROOT)
			// Hung off the save (not screen close) so a toggle takes effect the moment it is clicked.
			.onSaved(() -> {
				HudLayout.configUpdated = true;
				RecipeTweaks.apply();
				StackSizes.apply();
				UniTweaksBridge.push(ConfigManager.tree());
				com.periut.retronetwork.debug.NetTrace.refresh();
			});

		// Pack defaults another mod set before this ran (see RetroTweaksConfig).
		RetroTweaksConfig.applyPending();

		// Registration already saved the file, but before the hook was attached; save once more so the
		// recipes and stack sizes are built from the values just loaded.
		config.save();
	}

	/**
	 * Options whose key changed, old to new, as {section, old, new}. The file is rewritten on every
	 * load with only current keys, so the old value is moved over before the tree reads it.
	 */
	private static final String[][] RENAMED = {
		{"mobs", "noWaterDarkening", "improveEntityWaterDarkening"},
	};

	@SuppressWarnings("unchecked")
	private static void migrateRenamedKeys() {
		java.nio.file.Path file = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve(RetroTweaks.MOD_ID + ".json");
		if (!java.nio.file.Files.exists(file)) return;
		try {
			java.util.Map<String, Object> json = com.periut.retroapi.util.Json.parseObject(
				java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8));
			boolean changed = false;
			for (String[] rename : RENAMED) {
				if (!(json.get(rename[0]) instanceof java.util.Map<?, ?> raw)) continue;
				java.util.Map<String, Object> section = (java.util.Map<String, Object>) raw;
				if (!section.containsKey(rename[1])) continue;
				Object value = section.remove(rename[1]);
				if (!section.containsKey(rename[2])) section.put(rename[2], value);
				if (json.get("_userSet") instanceof java.util.List<?> list) {
					java.util.List<Object> userSet = (java.util.List<Object>) list;
					int i = userSet.indexOf(rename[0] + "." + rename[1]);
					if (i >= 0) userSet.set(i, rename[0] + "." + rename[2]);
				}
				changed = true;
			}
			if (changed) {
				java.nio.file.Files.writeString(file, com.periut.retroapi.util.Json.write(json), java.nio.charset.StandardCharsets.UTF_8);
			}
		} catch (Exception e) {
			RetroTweaks.LOGGER.warn("Could not migrate renamed RetroTweaks options", e);
		}
	}

	/**
	 * Options that moved to another section, as {old section, old key, new section, new key}. A value moves
	 * only if the player had set it (it is in {@code _userSet}); otherwise the new default applies, which is
	 * how "Old Spawn Egg Textures" comes on for everyone who never touched the old "Classic" toggle.
	 */
	private static final String[][] MOVED = {
		{"blocks", "oldCobblestoneTexture", "textures", "oldCobblestoneTexture"},
		{"blocks", "classicSpawnEggTextures", "textures", "oldSpawnEggTextures"},
	};

	@SuppressWarnings("unchecked")
	private static void migrateMovedKeys() {
		java.nio.file.Path file = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve(RetroTweaks.MOD_ID + ".json");
		if (!java.nio.file.Files.exists(file)) return;
		try {
			java.util.Map<String, Object> json = com.periut.retroapi.util.Json.parseObject(
				java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8));
			java.util.List<Object> userSet = json.get("_userSet") instanceof java.util.List<?> list
				? (java.util.List<Object>) list : new java.util.ArrayList<>();
			boolean changed = false;
			for (String[] move : MOVED) {
				if (!(json.get(move[0]) instanceof java.util.Map<?, ?> raw)) continue;
				java.util.Map<String, Object> from = (java.util.Map<String, Object>) raw;
				if (!from.containsKey(move[1])) continue;
				Object value = from.remove(move[1]);
				changed = true;
				int i = userSet.indexOf(move[0] + "." + move[1]);
				if (i < 0) continue;
				userSet.remove(i);
				java.util.Map<String, Object> to = (java.util.Map<String, Object>) json.computeIfAbsent(move[2],
					k -> new java.util.LinkedHashMap<String, Object>());
				if (!to.containsKey(move[3])) {
					to.put(move[3], value);
					userSet.add(move[2] + "." + move[3]);
				}
			}
			if (changed) {
				json.put("_userSet", userSet);
				java.nio.file.Files.writeString(file, com.periut.retroapi.util.Json.write(json), java.nio.charset.StandardCharsets.UTF_8);
			}
		} catch (Exception e) {
			RetroTweaks.LOGGER.warn("Could not move RetroTweaks options to their new section", e);
		}
	}

	/**
	 * RetroNetwork's options used to live in six files of their own; they are the "networking" section now.
	 * Old file, then each of its sections and where that section went under {@code networking}.
	 */
	private static final String[][] NETWORKING_FILES = {
		{"retronetwork", "transport", "transport", "display", "display", "server", "server", "debug", "debug"},
		{"retronetwork_predict", "predict", "prediction"},
		{"retronetwork_chunk", "server", "chunks.server", "client", "chunks.client"},
		{"retronetwork_sync", "server", "sync.server", "client", "sync.client"},
		{"retronetwork_tracking", "server", "tracking.server", "client", "tracking.client"},
		{"retronetwork_modsync", "server", "modPackets"},
	};

	/**
	 * Once, while {@code retrotweaks.json} has no "networking" section: copy the values (and which of them the
	 * player set) from the old {@code retronetwork*.json} files into it. The old files are left as they were.
	 */
	@SuppressWarnings("unchecked")
	private static void migrateNetworkingFiles() {
		java.nio.file.Path dir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
		java.nio.file.Path file = dir.resolve(RetroTweaks.MOD_ID + ".json");
		try {
			java.util.Map<String, Object> json = java.nio.file.Files.exists(file)
				? com.periut.retroapi.util.Json.parseObject(java.nio.file.Files.readString(file, java.nio.charset.StandardCharsets.UTF_8))
				: new java.util.LinkedHashMap<>();
			if (json.containsKey("networking")) return;
			java.util.Map<String, Object> networking = new java.util.LinkedHashMap<>();
			java.util.List<Object> userSet = json.get("_userSet") instanceof java.util.List<?> list
				? (java.util.List<Object>) list : new java.util.ArrayList<>();
			boolean found = false;
			for (String[] entry : NETWORKING_FILES) {
				java.nio.file.Path old = dir.resolve(entry[0] + ".json");
				if (!java.nio.file.Files.exists(old)) continue;
				java.util.Map<String, Object> oldJson = com.periut.retroapi.util.Json.parseObject(
					java.nio.file.Files.readString(old, java.nio.charset.StandardCharsets.UTF_8));
				for (int i = 1; i + 1 < entry.length; i += 2) {
					if (!(oldJson.get(entry[i]) instanceof java.util.Map<?, ?> section)) continue;
					java.util.Map<String, Object> target = networking;
					for (String part : entry[i + 1].split("\\.")) {
						target = (java.util.Map<String, Object>) target.computeIfAbsent(part, k -> new java.util.LinkedHashMap<String, Object>());
					}
					target.putAll((java.util.Map<String, Object>) section);
					if (oldJson.get("_userSet") instanceof java.util.List<?> oldUserSet) {
						for (Object path : oldUserSet) {
							String p = String.valueOf(path);
							if (p.startsWith(entry[i] + ".")) userSet.add("networking." + entry[i + 1] + p.substring(entry[i].length()));
						}
					}
					found = true;
				}
			}
			if (!found) return;
			json.put("networking", networking);
			json.put("_userSet", userSet);
			java.nio.file.Files.createDirectories(dir);
			java.nio.file.Files.writeString(file, com.periut.retroapi.util.Json.write(json), java.nio.charset.StandardCharsets.UTF_8);
			RetroTweaks.LOGGER.info("Moved RetroNetwork's settings into {} (Networking)", file.getFileName());
		} catch (Exception e) {
			RetroTweaks.LOGGER.warn("Could not move RetroNetwork's settings into RetroTweaks' config", e);
		}
	}

	public static void save() {
		if (config != null) config.save();
	}
}
