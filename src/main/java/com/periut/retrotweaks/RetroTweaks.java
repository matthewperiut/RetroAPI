package com.periut.retrotweaks;

import com.periut.retrotweaks.compat.MixinVeto;
import com.periut.retrotweaks.compat.Mods;
import com.periut.retrotweaks.compat.UniTweaksCompat;
import com.periut.retrotweaks.config.ConfigManager;

import net.fabricmc.api.ModInitializer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * RetroTweaks entry point.
 *
 * <p>Runs on the loader's plain {@code main} entrypoint. Anything that needs a later moment (recipes,
 * item stack sizes) hooks the vanilla class that owns it; content that goes through RetroAPI's
 * registries is registered from RetroAPI's own {@code retroapi} entrypoint instead (see {@link
 * com.periut.retrotweaks.compat.retroapi.RetroTweaksRetroInitializer}), the only hook RetroAPI
 * orders relative to its own readiness.
 */
public class RetroTweaks implements ModInitializer {

	public static final String MOD_ID = "retrotweaks";
	public static final Logger LOGGER = LogManager.getLogger("RetroTweaks");

	@Override
	public void onInitialize() {
		// Second attempt (the first is in RetroTweaksMixinPlugin.onLoad) in case the mixin
		// transformer was not live that early; register() is idempotent.
		MixinVeto.register();
		ConfigManager.load();
		// StationAPI stores sections its own way; the empty-section skip reads RetroAPI chunk data it lacks.
		boolean stationApi = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("stationapi");
		com.periut.retroapi.world.RandomTicks.skipEmptySections = () -> !stationApi && com.periut.retrotweaks.config.Config.SYSTEM.randomTickSections;
		UniTweaksCompat.onInitialize();

		if (Mods.HAS_UNITWEAKS) {
			LOGGER.debug("UniTweaks detected - the features RetroTweaks shares with it are disabled.");
		}
		if (Mods.HAS_RETROAUTH) {
			LOGGER.debug("RetroAuth detected - RetroTweaks' session and skin features are disabled.");
		}
	}
}
