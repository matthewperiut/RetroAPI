package com.periut.retronetwork.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retronetwork.NetConfig;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.server.entity.EntityTracker;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * "Item Update Interval". Vanilla reports a dropped item's position every 20 ticks. The client simulates
 * the item in between from its spawn velocity, but its result differs from the server's (quantized
 * spawn position and velocity, entity pushing, merging), so the item visibly teleports once a second while
 * it is moving. Shorter intervals mean smaller, more frequent corrections. Plain vanilla packets, so vanilla
 * clients benefit too.
 */
@Mixin(EntityTracker.class)
public abstract class ItemTrackingIntervalMixin {

	@WrapOperation(method = "onEntityAdded", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/entity/EntityTracker;startTracking(Lnet/minecraft/entity/Entity;IIZ)V"))
	private void retronetwork$itemInterval(EntityTracker tracker, Entity entity, int distance, int interval, boolean velocity, Operation<Void> original) {
		if (entity instanceof ItemEntity && interval == 20) {
			Integer configured = NetConfig.SERVER.itemUpdateInterval;
			if (configured != null && configured >= 1) interval = Math.min(configured, 20);
		}
		original.call(tracker, entity, distance, interval, velocity);
	}
}
