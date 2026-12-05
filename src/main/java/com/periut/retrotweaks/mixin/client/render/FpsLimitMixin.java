package com.periut.retrotweaks.mixin.client.render;

import com.periut.retrotweaks.feature.options.ModOptions;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.GameRenderer;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The frame limit slider, replacing vanilla's three-step Performance setting. From UniTweaks
 * (mixin.tweaks.fpslimitslider.GameRendererMixin).
 *
 * <p>Vanilla's {@code onFrameUpdate} picks a target of 200, 120 or 40 fps into a local depending
 * on the Performance option, then paces {@code renderFrame} against it. Like UniTweaks, this hooks
 * the reads that pick those tiers - the {@code CONSTANT 200} and the {@code GameOptions.fpsLimit}
 * field reads - which are more stable targets than a local ordinal. (The method is
 * {@code onFrameUpdate}; {@code GameRenderer} has no {@code render}.)
 *
 * <p>Numeric-cap half only, and stands aside for RetroDragon, which owns frame pacing on its
 * backend ({@link ModOptions#fpsLimitActive()} folds that in). The actual pacing and the VSync
 * stop live in {@code FpsLimitSyncMixin}.
 *
 * <p>At the VSync stop {@link ModOptions#frameLimit()} reads 0, and feeding 0 into the target
 * would divide by zero when a world loads. So the target is only substituted in
 * {@link ModOptions.FrameLimitMode#CAPPED}; at VSync and Unlimited vanilla's target stays.
 */
@Environment(EnvType.CLIENT)
@Mixin(GameRenderer.class)
public class FpsLimitMixin {

	@ModifyExpressionValue(method = "onFrameUpdate",
		at = @At(value = "CONSTANT", args = "intValue=200", ordinal = 0), require = 1)
	private int retrotweaks$modifyFpsTarget(int original) {
		if (ModOptions.fpsLimitActive() && ModOptions.frameLimitMode() == ModOptions.FrameLimitMode.CAPPED) {
			return ModOptions.frameLimit();
		}
		return original;
	}

	@ModifyExpressionValue(method = "onFrameUpdate",
		at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/option/GameOptions;fpsLimit:I", ordinal = 0), require = 1)
	private int retrotweaks$overridePerformanceLevel1(int original) {
		return ModOptions.fpsLimitActive() ? -1 : original;
	}

	@ModifyExpressionValue(method = "onFrameUpdate",
		at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/option/GameOptions;fpsLimit:I", ordinal = 1), require = 1)
	private int retrotweaks$overridePerformanceLevel2(int original) {
		return ModOptions.fpsLimitActive() ? -1 : original;
	}

	@ModifyExpressionValue(method = "onFrameUpdate",
		at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/option/GameOptions;fpsLimit:I", ordinal = 2), require = 1)
	private int retrotweaks$overridePerformanceLevel0(int original) {
		return ModOptions.fpsLimitActive() ? (ModOptions.frameLimited() ? 2 : 0) : original;
	}

	@ModifyExpressionValue(method = "onFrameUpdate",
		at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/option/GameOptions;fpsLimit:I", ordinal = 3), require = 1)
	private int retrotweaks$nukeSleep(int original) {
		return ModOptions.fpsLimitActive() ? -1 : original;
	}

	@ModifyExpressionValue(method = "onFrameUpdate",
		at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/option/GameOptions;fpsLimit:I", ordinal = 4), require = 1)
	private int retrotweaks$redirectMenuFpsLimit(int original) {
		return ModOptions.fpsLimitActive() ? (ModOptions.frameLimited() ? 2 : 0) : original;
	}
}
