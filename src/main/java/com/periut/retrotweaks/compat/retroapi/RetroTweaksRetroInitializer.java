package com.periut.retrotweaks.compat.retroapi;

import com.periut.retrotweaks.feature.fishing.Fishing;
import com.periut.retrotweaks.feature.scoring.achievement.ScoreAchievements;

import com.periut.retroapi.entrypoint.RetroModInitializer;

/**
 * RetroTweaks' half of RetroAPI's {@code retroapi} entrypoint (the {@code "retroapi"} key in
 * {@code fabric.mod.json}).
 *
 * <p>It exists for ORDER: the loader's {@code main} stage runs in an unspecified order relative to
 * RetroAPI's own init, so registering from {@link com.periut.retrotweaks.RetroTweaks#onInitialize()}
 * can run after RetroAPI has already fired its registration events. {@link
 * RetroModInitializer#initRetro()} is ordered by RetroAPI itself: after its registries are ready,
 * before its registration events fire, identically with or without StationAPI.
 */
public final class RetroTweaksRetroInitializer implements RetroModInitializer {

	@Override
	public void initRetro() {
		// FISHINFOODTWEAKS DISABLED - re-enable by uncommenting. Without this the four extra species are never
		// registered, so Fishing.nonVanillaFishAvailable() stays false and every downstream user
		// (smelting recipes, catch rolls) short-circuits on its own.
		// Fishing.registerNonVanillaFish();
		// Achievement/stat ids must agree between client and server, so this runs on both sides even
		// though the achievements screen is client-only. It only hooks AchievementRegistrationCallback,
		// which must be installed before RetroAPI raises the event - hence here, not `main`.
		ScoreAchievements.init();
	}
}
