package com.periut.retrotweaks.mixin.client.render;

import com.periut.retrotweaks.config.Config;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BedBlock;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.player.ClientPlayerEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Locks pitch/yaw while sleeping so the camera faces out of the bed instead of following the
 * mouse. Ported from UniTweaks GameRendererMixin (sleepingheadturningfix).
 */
@Environment(EnvType.CLIENT)
@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@WrapOperation(method = "onFrameUpdate", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/entity/player/ClientPlayerEntity;changeLookDirection(FF)V"))
	private void retrotweaks$disableTurning(ClientPlayerEntity instance, float cursorDeltaX, float cursorDeltaY,
			Operation<Void> original) {
		// The mouse can still be grabbed for a frame after the world (and with it the player) is gone,
		// as when the client leaves a world without opening a screen. There is nothing to turn then.
		if (instance == null) {
			return;
		}
		if (!instance.isSleeping() || !Config.BUGFIXES.sleepingCameraRotationFix) {
			original.call(instance, cursorDeltaX, cursorDeltaY);
			return;
		}

		instance.pitch = 0;
		instance.yaw = retrotweaks$getSleepingRotation(instance);
		original.call(instance, 0.0F, 0.0F);
	}

	@Unique
	private float retrotweaks$getSleepingRotation(ClientPlayerEntity player) {
		if (player.sleepingPos != null) {
			int bedMeta = player.world.getBlockMeta(player.sleepingPos.x, player.sleepingPos.y, player.sleepingPos.z);
			return switch (BedBlock.getDirection(bedMeta)) {
				case 0 -> 180.0F;
				case 1 -> 270.0F;
				case 3 -> 90.0F;
				default -> 0.0F;
			};
		}

		return 0.0F;
	}
}
