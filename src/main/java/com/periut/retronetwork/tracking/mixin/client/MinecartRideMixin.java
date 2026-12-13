package com.periut.retronetwork.tracking.mixin.client;

import com.periut.retronetwork.tracking.client.RiddenVehicle;

import net.minecraft.entity.vehicle.MinecartEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link RiddenVehicle} on the minecart: queue the server's positions while this player rides it. */
@Mixin(MinecartEntity.class)
public abstract class MinecartRideMixin implements RiddenVehicle.Lerp {
	@Shadow private int clientInterpolationSteps;
	@Shadow private double clientX;
	@Shadow private double clientY;
	@Shadow private double clientZ;
	@Shadow private double clientPitch;
	@Shadow private double clientYaw;

	@Unique private final RiddenVehicle.State retronetwork$ride = new RiddenVehicle.State();

	@Override
	public RiddenVehicle.State retronetwork$ride() {
		return this.retronetwork$ride;
	}

	@Override
	public void retronetwork$lerpTo(double x, double y, double z, double pitch, double yaw, int steps) {
		this.clientX = x;
		this.clientY = y;
		this.clientZ = z;
		this.clientPitch = pitch;
		this.clientYaw = yaw;
		this.clientInterpolationSteps = steps;
	}

	@Override
	public int retronetwork$lerpSteps() {
		return this.clientInterpolationSteps;
	}

	@Inject(method = "setPositionAndAnglesAvoidEntities", at = @At("HEAD"), cancellable = true)
	private void retronetwork$queueRidden(double x, double y, double z, float pitch, float yaw, int steps, CallbackInfo ci) {
		if (RiddenVehicle.offer((MinecartEntity) (Object) this, x, y, z, pitch, yaw)) ci.cancel();
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void retronetwork$playRidden(CallbackInfo ci) {
		RiddenVehicle.tick((MinecartEntity) (Object) this);
	}
}
