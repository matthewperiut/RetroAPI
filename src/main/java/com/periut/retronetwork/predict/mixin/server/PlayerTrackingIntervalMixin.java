package com.periut.retronetwork.predict.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retronetwork.NetConfig;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.entity.EntityTracker;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * "Player Update Interval" (server): how often a player's position goes to the players watching them. Vanilla 2.
 * Plain vanilla packets, so any client benefits.
 */
@Mixin(EntityTracker.class)
public abstract class PlayerTrackingIntervalMixin {

	@WrapOperation(method = "onEntityAdded", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/entity/EntityTracker;startTracking(Lnet/minecraft/entity/Entity;II)V"))
	private void retronetwork$playerInterval(EntityTracker tracker, Entity entity, int distance, int interval, Operation<Void> original) {
		if (entity instanceof ServerPlayerEntity && interval == 2) {
			Integer configured = NetConfig.SERVER.playerUpdateInterval;
			if (configured != null && configured >= 1) interval = Math.min(configured, 2);
		}
		original.call(tracker, entity, distance, interval);
	}
}
