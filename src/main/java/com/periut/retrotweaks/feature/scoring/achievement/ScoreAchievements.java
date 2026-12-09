package com.periut.retrotweaks.feature.scoring.achievement;

import com.periut.retroapi.achievement.AchievementPage;
import com.periut.retroapi.achievement.RetroAchievements;
import com.periut.retroapi.achievement.event.AchievementRegistrationCallback;
import com.periut.retrotweaks.RetroTweaks;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.scoring.Score;
import com.periut.retrotweaks.mixin.achievement.AchievementDescriptionAccessor;
import com.periut.retrotweaks.util.Players;

import net.minecraft.achievement.Achievement;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

/**
 * WhatAreYouScoring's three "WAYS" achievement pages (Basic, Days, 404 Challenge), rebuilt on
 * RetroAPI's achievement registry in place of the StationAPI one the source mod used.
 *
 * <p>Reads the EXISTING per-player score ({@link Score#of}), which the scoring mixins already track
 * for the HUD and death screen; nothing here recomputes a score or changes what gets saved.
 */
public final class ScoreAchievements {

	private ScoreAchievements() {}

	/**
	 * Called once, on both sides (achievement/stat ids must agree between client and server), from
	 * {@link com.periut.retrotweaks.compat.retroapi.RetroTweaksRetroInitializer#initRetro()} - the
	 * registration hook only sees the event if it is installed before RetroAPI fires it, which
	 * {@code initRetro()} guarantees and the plain {@code main} entrypoint does not.
	 */
	public static void init() {
		// Page visibility follows a setting, so it is answered fresh before every screen is built.
		AchievementPage.onBeforeScreen(ScoreAchievements::applyPageVisibility);
		// register(), not EVENT.register(): the difference decides whether a late listener runs at
		// all under StationAPI.
		AchievementRegistrationCallback.register(() -> {
			try {
				WaysBasicAchievements.register();
				WaysDaysAchievements.register();
				Ways404Achievements.register();
				RetroTweaks.LOGGER.debug("RetroAPI detected - registered WhatAreYouScoring's three WAYS achievement pages.");
			} catch (Throwable t) {
				RetroTweaks.LOGGER.warn("Could not register the WAYS achievement pages with RetroAPI", t);
			}
		});
	}

	static AchievementPage newPage(String path) {
		return new AchievementPage(NamespacedIdentifiers.from(RetroTweaks.MOD_ID, path));
	}

	/** Registers a block-icon achievement (auto-allocated id) named {@code retrotweaks.<path>}. */
	static Achievement register(String path, int column, int row, Block icon, Achievement parent) {
		return RetroAchievements.register(NamespacedIdentifiers.from(RetroTweaks.MOD_ID, path),
			RetroTweaks.MOD_ID + "." + path, column, row, icon, parent);
	}

	/** Same as above, for an item-icon achievement. */
	static Achievement register(String path, int column, int row, Item icon, Achievement parent) {
		return RetroAchievements.register(NamespacedIdentifiers.from(RetroTweaks.MOD_ID, path),
			RetroTweaks.MOD_ID + "." + path, column, row, icon, parent);
	}

	/**
	 * Puts the three pages where the setting says they belong: beside the vanilla page on the
	 * achievements screen, or hidden and reachable only through the game menu's WAYS button. A hidden
	 * page keeps its achievements, progress and ids; only the screen's own navigation skips it.
	 */
	public static void applyPageVisibility() {
		boolean hidden = !Boolean.TRUE.equals(Config.SCORING.waysAchievementPages);
		// A page whose scoring is switched off is not shown anywhere (screen, viewer, or - via the
		// page claiming them - the vanilla tree). Its achievements stay registered so stat ids and
		// saved progress are untouched.
		apply(WaysBasicAchievements.page, hidden, Config.SCORING.basic.enabled);
		apply(WaysDaysAchievements.page, hidden, Config.SCORING.days.enabled);
		// The 404 challenge is off by default and opt-in; once switched on it gets its own tab on the
		// achievements screen whatever the WAYS-pages setting, rather than only in the WAYS viewer.
		apply(Ways404Achievements.page, false, Config.SCORING.challenge404.enabled);
	}

	private static void apply(AchievementPage page, boolean hidden, Boolean enabled) {
		if (page == null) return;
		page.setDisabled(!Boolean.TRUE.equals(enabled));
		page.setHidden(hidden);
	}

	/**
	 * Refreshes every page's live descriptions (and grants newly-met ones) from the local player's
	 * own score. Called from the achievements screen, client side only. A no-op when there is no
	 * local player to read.
	 */
	public static void refresh() {
		applyPageVisibility();
		PlayerEntity player = Players.local();
		if (player == null) return;
		Score.Fields f = Score.of(player);
		boolean showScore = Boolean.TRUE.equals(Config.SCORING.showScoreOnAchievement);

		if (Boolean.TRUE.equals(Config.SCORING.basic.enabled)) WaysBasicAchievements.refresh(player, f, showScore);
		if (Boolean.TRUE.equals(Config.SCORING.days.enabled)) WaysDaysAchievements.refresh(player, f, showScore);
		if (Boolean.TRUE.equals(Config.SCORING.challenge404.enabled)) {
			Ways404Achievements.refresh(player, f, showScore);
		}
	}

	/**
	 * One score's total as {@code ScoreHudMixin}/{@code DeathScreenScoreMixin} compute it: the live
	 * current score, plus the previous life's cumulative score when the difficulty death multiplier
	 * carries it forward.
	 */
	static int total(int current, int prevCumulative) {
		return current + (Boolean.TRUE.equals(Config.SCORING.difficultyDeathMultiplier) ? prevCumulative : 0);
	}

	/**
	 * Sets an achievement's live description text directly (not a translation key). A no-op for a
	 * null achievement (registration failed and was already logged).
	 */
	static void setDescription(Achievement achievement, String description) {
		if (achievement == null) return;
		((AchievementDescriptionAccessor) achievement).retrotweaks$setDescription(description);
	}

	/**
	 * Grants (vanilla {@code incrementStat}) an achievement once its condition is seen true; repeat
	 * calls are harmless. A no-op for a null achievement. "Never sleep"/"never wear armour" grant the
	 * moment the tracked event fires, as in WhatAreYouScoring, even though the event LOSES the
	 * challenge: the icon marks "this was tracked", the description carries success/failure.
	 */
	static void grantIf(PlayerEntity player, Achievement achievement, boolean unlocked) {
		if (achievement == null || !unlocked) return;
		player.incrementStat(achievement);
	}
}
