package com.periut.retrotweaks.mixin.client;

import com.periut.retrotweaks.feature.options.ModOptions;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.util.ScreenScaler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The GUI scale slider, replacing vanilla's four fixed sizes. From UniTweaks.
 *
 * <p>Hooked on the read of {@code options.guiScale} rather than on the local it lands in:
 * StationAPI rewrites this constructor, so a {@code @ModifyVariable} keyed on a local ordinal finds
 * nothing and crashes the game. A field read is the same instruction whoever else has been here.
 *
 * <p>{@code require = 1}: a miss means the target broke and should fail loudly rather than leave
 * the slider silently inert.
 */
@Environment(EnvType.CLIENT)
@Mixin(ScreenScaler.class)
public class ScreenScalerMixin {

	/**
	 * The framebuffer size is only handed to this constructor, which runs every frame, so this is
	 * the cheapest place to keep the slider's ceiling current (a window resize fires no event here).
	 *
	 * <p>Must be {@code static}: an {@code @At("HEAD")} inject into a constructor runs before
	 * {@code super()}, and Mixin rejects a non-static handler there.
	 */
	@Inject(method = "<init>", at = @At("HEAD"))
	private static void retrotweaks$trackScaleCeiling(GameOptions options, int framebufferWidth, int framebufferHeight, CallbackInfo ci) {
		ModOptions.updateGuiScaleCeiling(framebufferWidth, framebufferHeight);
	}

	@ModifyExpressionValue(method = "<init>",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/option/GameOptions;guiScale:I"), require = 1)
	private int retrotweaks$guiScale(int vanilla) {
		if (!ModOptions.enabled(ModOptions.guiScaleOption)) return vanilla;
		// 0 keeps vanilla's "as large as fits" behaviour, which the slider's leftmost step means too.
		return ModOptions.guiScaleSteps();
	}
}
