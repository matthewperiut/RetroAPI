package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.HurtTilt;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The health-update half of a hit does not restart a camera tilt already playing (see {@link HurtTilt}). Observes and restores only. */
@Mixin(ClientPlayerEntity.class)
public class ClientPlayerHurtMixin {

	@Inject(method = "damageTo", at = @At("HEAD"))
	private void retronetwork$tiltBefore(int health, CallbackInfo ci) {
		HurtTilt.before((LivingEntity) (Object) this);
	}

	@Inject(method = "damageTo", at = @At("TAIL"))
	private void retronetwork$tiltAfter(int health, CallbackInfo ci) {
		HurtTilt.after((LivingEntity) (Object) this);
	}
}
