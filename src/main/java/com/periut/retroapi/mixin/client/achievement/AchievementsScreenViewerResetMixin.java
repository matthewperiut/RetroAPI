package com.periut.retroapi.mixin.client.achievement;

import com.periut.retroapi.achievement.AchievementPage;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.AchievementsScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every new achievements screen starts on the ordinary pages.
 *
 * <p>A viewer (see {@link AchievementPage#setViewingHidden}) is this same screen with navigation
 * pointed at the hidden pages, so something has to end that mode. The constructor is the one point
 * every route in passes exactly once ({@code removed()} is inherited, so cannot be injected here).
 * Whoever opens a viewer therefore builds its screen FIRST and arms the mode SECOND.
 *
 * <p>Must stay its own file on RetroAPI's side, in neither the StationAPI nor the UniTweaks skip
 * lists: a reset that must always run cannot live in a mixin that is allowed to stand down.
 */
@Mixin(AchievementsScreen.class)
@Environment(EnvType.CLIENT)
public class AchievementsScreenViewerResetMixin {

	@Inject(method = "<init>", at = @At("RETURN"))
	private void retroapi$startOnOrdinaryPages(CallbackInfo ci) {
		AchievementPage.setViewingHidden(false);
		// Bring every page's visibility up to date before anything reads it: StationAPI's mirror
		// reconciles at init HEAD and RetroAPI's navigation draws from init TAIL, and mixin config
		// order is not ours to assume, so the constructor is the only moment early enough.
		AchievementPage.prepare();
	}
}
