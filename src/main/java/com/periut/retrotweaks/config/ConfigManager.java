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
		config = RetroConfigs.register(RetroTweaks.MOD_ID, "RetroTweaks", Config.ROOT)
			// Hung off the save (not screen close) so a toggle takes effect the moment it is clicked.
			.onSaved(() -> {
				HudLayout.configUpdated = true;
				RecipeTweaks.apply();
				StackSizes.apply();
				UniTweaksBridge.push(ConfigManager.tree());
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

	public static void save() {
		if (config != null) config.save();
	}
}
