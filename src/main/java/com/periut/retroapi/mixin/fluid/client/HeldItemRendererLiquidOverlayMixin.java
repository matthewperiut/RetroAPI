package com.periut.retroapi.mixin.fluid.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.fluid.RetroLiquidAppearance;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The underwater screen overlay ({@code /misc/water.png}) tinted by the liquid at the player's eyes. */
@Mixin(HeldItemRenderer.class)
@Environment(EnvType.CLIENT)
public class HeldItemRendererLiquidOverlayMixin {
	@Shadow private Minecraft minecraft;

	@WrapOperation(method = "renderUnderwaterOverlay", at = @At(value = "INVOKE",
		target = "Lorg/lwjgl/opengl/GL11;glColor4f(FFFF)V", ordinal = 0, remap = false))
	private void retroapi$liquidOverlayColor(float r, float g, float b, float a, Operation<Void> original) {
		RetroLiquidAppearance appearance = RetroLiquidAppearance.atEyes(this.minecraft.player);
		if (appearance != null) {
			int rgb = appearance.overlayTint();
			r *= ((rgb >> 16) & 0xFF) / 255.0F;
			g *= ((rgb >> 8) & 0xFF) / 255.0F;
			b *= (rgb & 0xFF) / 255.0F;
			if (appearance.overlayAlpha() >= 0.0F) {
				a = appearance.overlayAlpha();
			}
		}
		original.call(r, g, b, a);
	}
}
