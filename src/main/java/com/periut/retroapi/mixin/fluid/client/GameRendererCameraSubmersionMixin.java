package com.periut.retroapi.mixin.fluid.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.client.render.CameraSubmersion;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Underwater/lava fog colour and density follow where the camera is (modern behaviour), not the
 * camera entity's eyes: in third person a submerged player seen from above the water gets clear
 * air, and a camera below the surface gets underwater fog. First person is unchanged. Rendering
 * only - breathing, swimming and every other {@code isInFluid} caller still use the eyes.
 */
@Mixin(GameRenderer.class)
@Environment(EnvType.CLIENT)
public abstract class GameRendererCameraSubmersionMixin {
	@Shadow private Minecraft client;

	@Shadow
	protected abstract void applyCameraTransform(float tickDelta);

	/** Runs before the frame's first fog decision (fog colours come before the camera transform). */
	@Inject(method = "updateSkyAndFogColors", at = @At("HEAD"))
	private void retroapi$locateCamera(float tickDelta, CallbackInfo ci) {
		CameraSubmersion.update(this.client, tickDelta, () -> this.applyCameraTransform(tickDelta));
	}

	@WrapOperation(method = {"updateSkyAndFogColors", "applyFog"}, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/entity/LivingEntity;isInFluid(Lnet/minecraft/block/material/Material;)Z"))
	private boolean retroapi$cameraInFluid(LivingEntity camera, Material material, Operation<Boolean> original) {
		if (!CameraSubmersion.isDetached()) {
			return original.call(camera, material);
		}
		return CameraSubmersion.isIn(camera, material);
	}
}
