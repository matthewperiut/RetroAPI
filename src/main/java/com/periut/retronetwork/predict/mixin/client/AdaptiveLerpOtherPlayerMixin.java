package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.AdaptiveLerp;
import com.periut.retronetwork.predict.client.RemoteMotion;

import net.minecraft.client.network.OtherPlayerEntity;
import net.minecraft.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Other players override the method with their own lerp fields and never call LivingEntity's. */
@Mixin(OtherPlayerEntity.class)
public class AdaptiveLerpOtherPlayerMixin {
	@Inject(method = "setPositionAndAnglesAvoidEntities", at = @At("HEAD"))
	private void retronetwork$serverPosition(double x, double y, double z, float yaw, float pitch, int steps, CallbackInfo ci) {
		RemoteMotion.onServerPosition((LivingEntity) (Object) this, x, y, z);
	}

	@ModifyVariable(method = "setPositionAndAnglesAvoidEntities", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int retronetwork$adaptiveSteps(int steps) {
		return AdaptiveLerp.steps((LivingEntity) (Object) this, steps);
	}
}
