package com.periut.retrotweaks.mixin.client.frontview;

import com.periut.retrotweaks.feature.options.ModOptions;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.hud.InGameHud;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Front View "Hide HUD" mode: hides the crosshair in both third-person views. Normal mode draws it. */
@Environment(EnvType.CLIENT)
@Mixin(InGameHud.class)
public class FrontViewHudMixin {

	@Shadow private Minecraft minecraft;

	@WrapOperation(method = "render", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V", ordinal = 2))
	private void retrotweaks$hideCrosshair(InGameHud hud, int x, int y, int u, int v, int width, int height,
			Operation<Void> original) {
		if (ModOptions.hideThirdPersonCrosshair(this.minecraft)) return;
		original.call(hud, x, y, u, v, width, height);
	}
}
