package com.periut.retrotweaks.mixin.client.gui;

import com.periut.retrotweaks.client.gui.multiplayer.MultiplayerScreen;
import com.periut.retrotweaks.compat.UniTweaksCompat;
import com.periut.retrotweaks.feature.hud.HudLayout;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {

	@Inject(method = "init", at = @At("TAIL"))
	private void retrotweaks$onInit(CallbackInfo ci) {
		// The first title screen is the earliest point every mod has finished initialising, which
		// the UniTweaks config adjustment has to wait for.
		UniTweaksCompat.patchIfNeeded();
	}

	/**
	 * Sends the "Multiplayer" button to {@link MultiplayerScreen} instead of vanilla's single-field
	 * one. From MojangFix's "Enable Multiplayer Server Changes". The multiplayer button's is the
	 * third {@code setScreen} call in {@code TitleScreen.buttonClicked} - ordinal 2.
	 */
	@WrapOperation(method = "buttonClicked", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screen/Screen;)V", ordinal = 2))
	private void retrotweaks$openMultiplayerScreen(Minecraft minecraft, Screen screen, Operation<Void> original) {
		original.call(minecraft, new MultiplayerScreen(this));
	}

	// From HudTweaks by Telvarost: forces a HUD layout recompute whenever the title screen is
	// (re)initialized, as a safety net alongside the config-save listener.
	@Inject(method = "init", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$onInitHudLayout(CallbackInfo ci) {
		HudLayout.configUpdated = true;
	}
}
