package com.periut.retrotweaks.feature.scoring.achievement;

import com.periut.retroapi.achievement.AchievementPage;
import com.periut.retrotweaks.feature.scoring.Score;

import net.minecraft.achievement.Achievement;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;

/**
 * "WAYS: Basic" - WhatAreYouScoring's {@code WaysBasicAchievements}/{@code WaysBasicAchievementPage},
 * ported onto RetroAPI's registry. Every field is {@code null} until {@link #register()} runs (see
 * {@link ScoreAchievements#init()}).
 */
final class WaysBasicAchievements {

	private WaysBasicAchievements() {}

	static Achievement start;
	static Achievement blocksPlaced;
	static Achievement blocksRemoved;
	static Achievement monsterKills;
	static Achievement passiveKills;

	/** Kept so {@link ScoreAchievements#applyPageVisibility()} can hide or show it after registration. */
	static AchievementPage page;

	static void register() {
		page = ScoreAchievements.newPage("waysbasic");

		start = ScoreAchievements.register("start_basic", 0, 0, Item.BOOK, null);
		blocksPlaced = ScoreAchievements.register("block_placed", 2, 0, Block.COBBLESTONE, start);
		blocksRemoved = ScoreAchievements.register("block_removed", 0, 2, Block.DIRT, start);
		monsterKills = ScoreAchievements.register("monster_mob_killed", 0, -2, Item.BONE, start);
		passiveKills = ScoreAchievements.register("passive_mob_killed", -2, 0, Item.LEATHER, start);

		page.addAchievements(start, blocksPlaced, blocksRemoved, monsterKills, passiveKills);
	}

	/** Mirrors WhatAreYouScoring's {@code WaysBasicAchievements.updateAchievementCounts()}. */
	static void refresh(PlayerEntity player, Score.Fields f, boolean showScore) {
		if (start == null) return;

		String startDesc = "Scores each block placed/removed and each mob killed.";
		if (showScore) {
			startDesc += "\n\nScore: " + ScoreAchievements.total(f.CurrentBasicScore, f.PrevCumulativeBasicScore);
		}
		ScoreAchievements.setDescription(start, startDesc);
		ScoreAchievements.setDescription(blocksPlaced, "Count: " + f.BLOCKS_PLACED);
		ScoreAchievements.setDescription(blocksRemoved, "Count: " + f.BLOCKS_REMOVED);
		ScoreAchievements.setDescription(monsterKills, "Count: " + f.MONSTER_MOBS_KILLED);
		ScoreAchievements.setDescription(passiveKills, "Count: " + f.PASSIVE_MOBS_KILLED);

		ScoreAchievements.grantIf(player, start, true);
		ScoreAchievements.grantIf(player, blocksPlaced, f.BLOCKS_PLACED > 0);
		ScoreAchievements.grantIf(player, blocksRemoved, f.BLOCKS_REMOVED > 0);
		ScoreAchievements.grantIf(player, monsterKills, f.MONSTER_MOBS_KILLED > 0);
		ScoreAchievements.grantIf(player, passiveKills, f.PASSIVE_MOBS_KILLED > 0);
	}
}
