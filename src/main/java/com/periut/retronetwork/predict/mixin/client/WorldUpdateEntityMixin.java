package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.EntitySmoothing;
import com.periut.retronetwork.predict.client.RemoteMotion;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies one step of a stored position correction, extrapolation and predicted knockback around the entity's own tick. */
@Mixin(World.class)
public class WorldUpdateEntityMixin {

	@Inject(method = "updateEntity(Lnet/minecraft/entity/Entity;Z)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;tick()V", shift = At.Shift.AFTER))
	private void retronetwork$stepCorrection(Entity entity, boolean requireLoaded, CallbackInfo ci) {
		EntitySmoothing.step(entity);
		RemoteMotion.afterTick(entity);
	}

	/** Takes a predicted knockback offset off before the tick, so the lerp runs on the server's position. */
	@Inject(method = "updateEntity(Lnet/minecraft/entity/Entity;Z)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;tick()V"))
	private void retronetwork$removeOffset(Entity entity, boolean requireLoaded, CallbackInfo ci) {
		RemoteMotion.beforeTick(entity);
	}
}
