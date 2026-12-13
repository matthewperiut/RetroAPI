package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.EntitySmoothing;

import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Server position updates for smoothed entity types become a stored error instead of a snap. Cancels only for
 * a client-world entity of a registered type with a correction under four blocks.
 */
@Mixin(Entity.class)
public class EntitySmoothingMixin implements EntitySmoothing.Smoothed {

	@Unique private final double[] retronetwork$error = new double[4];

	@Override
	public double[] retronetwork$error() {
		return this.retronetwork$error;
	}

	@Inject(method = "setPositionAndAnglesAvoidEntities", at = @At("HEAD"), cancellable = true)
	private void retronetwork$smoothCorrection(double x, double y, double z, float yaw, float pitch, int steps, CallbackInfo ci) {
		if (EntitySmoothing.capture((Entity) (Object) this, x, y, z, yaw, pitch)) {
			ci.cancel();
		}
	}
}
