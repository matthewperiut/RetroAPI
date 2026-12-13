package com.periut.retronetwork.tracking.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retronetwork.tracking.TrackingConfig;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.server.entity.EntityTracker;
import net.minecraft.server.entity.EntityTrackerEntry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Aimed Projectile Spawn. A skeleton spawns its arrow before aiming it ({@code world.spawnEntity} comes before
 * {@code setVelocity}), and the tracker sends the spawn packet at once, so watchers get the arrow's constructor
 * velocity: 1.5 blocks a tick along the skeleton's stale facing instead of 0.6 toward its target. Arrows are
 * tracked without velocity updates, so the client flies that wrong arrow for 20 ticks, then snaps it. Here an
 * arrow not shot by a player is announced at the end of the tick (the tracker's own first update, which vanilla
 * also runs) instead, after it was aimed; it may have flown its first tick by then, and the packet carries that
 * position and velocity, so the client's copy follows the server's path. Player arrows are unchanged (their
 * velocity is set in the constructor, and the client's predicted shot is matched to the immediate spawn).
 */
@Mixin(EntityTracker.class)
public class ProjectileSpawnMixin {

	@WrapOperation(method = "startTracking(Lnet/minecraft/entity/Entity;IIZ)V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/entity/EntityTrackerEntry;updateListeners(Ljava/util/List;)V"))
	private void retronetwork$spawnAfterAim(EntityTrackerEntry entry, List<?> players, Operation<Void> original, @Local(argsOnly = true) Entity entity) {
		if (entity instanceof ArrowEntity arrow && !(arrow.owner instanceof PlayerEntity)
			&& Boolean.TRUE.equals(TrackingConfig.SERVER.aimedProjectileSpawn)) {
			return;
		}
		original.call(entry, players);
	}
}
