package com.periut.retrotweaks.mixin.client.gui;

import com.periut.retrotweaks.feature.scoring.achievement.ScoreAchievements;

import net.minecraft.client.gui.screen.AchievementsScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Refreshes the WAYS achievement pages' live descriptions (and grants) every time the achievements
 * screen opens or resizes. Hooked on {@code init()} so it works however the player got here.
 */
@Mixin(AchievementsScreen.class)
public abstract class AchievementScoreRefreshMixin {

	@Inject(method = "init", at = @At("TAIL"))
	private void retrotweaks$refreshScoreAchievements(CallbackInfo ci) {
		ScoreAchievements.refresh();
	}
}
