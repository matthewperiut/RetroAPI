package com.periut.retronetwork.sync.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retronetwork.sync.SyncConfig;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayNetworkHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Getting into or out of a boat or minecart: beta's server follows the vehicle packet with a teleport to
 * where IT put the player. The client has already placed itself on its own copy of the vehicle (which is
 * a few ticks behind the server's, more with ping), so getting out of anything moving snapped the player
 * back or forth by a block or more, and the teleport also zeroed the player's motion.
 *
 * <p>The vehicle packet alone is enough: the client mounts and dismounts itself from it, and its next move
 * goes through the ordinary move check from the server's position, so a dismount spot inside a wall is
 * still corrected. Only the redundant teleport is dropped.
 */
@Mixin(ServerPlayerEntity.class)
public abstract class ServerVehicleSyncMixin {

	@WrapOperation(method = "setVehicle", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/network/ServerPlayNetworkHandler;teleport(DDDFF)V"))
	private void retronetwork$noVehicleTeleport(ServerPlayNetworkHandler handler, double x, double y, double z, float yaw, float pitch,
			Operation<Void> original) {
		if (SyncConfig.on(SyncConfig.SERVER.dismountSync)) return;
		original.call(handler, x, y, z, yaw, pitch);
	}
}
