package com.periut.retronetwork.sync.mixin.server;

import com.periut.retronetwork.sync.RetroSync;
import com.periut.retronetwork.sync.SyncConfig;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.play.PlayerMovePacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Server side of movement sync: logs every position reset sent while handling a move ({@code [RSYNC]}). */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerMoveSyncMixin {

	@Shadow private ServerPlayerEntity player;

	@Unique private PlayerMovePacket retronetwork$move;

	@Inject(method = "onPlayerMove", at = @At("HEAD"))
	private void retronetwork$moveStart(PlayerMovePacket packet, CallbackInfo ci) {
		this.retronetwork$move = packet;
	}

	/**
	 * Seen when mounting a minecart on a powered rail: the vehicle tick in the middle of onPlayerMove drops the
	 * cart's passenger, the player still points at the cart, and vanilla then calls the cart's
	 * updatePassengerPosition, which throws and disconnects the player ("Internal server error").
	 */
	@WrapOperation(method = "onPlayerMove", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/entity/Entity;updatePassengerPosition()V"))
	private void retronetwork$safePassenger(Entity vehicle, Operation<Void> original) {
		if (vehicle.passenger != null) {
			original.call(vehicle);
		} else if (SyncConfig.log()) {
			RetroSync.LOGGER.info("[RSYNC] " + this.player.name + " riding a " + vehicle.getClass().getSimpleName() + " that has no passenger; skipped");
		}
	}

	@Inject(method = "onPlayerMove", at = @At("RETURN"))
	private void retronetwork$moveEnd(PlayerMovePacket packet, CallbackInfo ci) {
		this.retronetwork$move = null;
		// Moves are ignored until the client echoes the last teleport; a client that never does is frozen
		// server-side while it walks on locally, which no correction ever reveals. Make it visible.
		if (!this.teleported) {
			if (++this.retronetwork$unconfirmed % 100 == 0 && SyncConfig.log()) {
				RetroSync.LOGGER.info(String.format("[RSYNC] %s: teleport to (%.3f %.3f %.3f) still unconfirmed after %d moves; last echo (%.3f %.3f %.3f)",
					this.player.name, this.teleportTargetX, this.teleportTargetY, this.teleportTargetZ, this.retronetwork$unconfirmed,
					packet.x, packet.y, packet.z));
			}
		} else {
			this.retronetwork$unconfirmed = 0;
		}
	}

	@Shadow private boolean teleported;
	@Shadow private double teleportTargetX;
	@Shadow private double teleportTargetY;
	@Shadow private double teleportTargetZ;
	@Unique private int retronetwork$unconfirmed;

	@Inject(method = "teleport", at = @At("HEAD"))
	private void retronetwork$logReset(double x, double y, double z, float yaw, float pitch, CallbackInfo ci) {
		PlayerMovePacket m = this.retronetwork$move;
		if (!SyncConfig.log()) return;
		ServerPlayerEntity p = this.player;
		if (m != null && m.changePosition) {
			RetroSync.LOGGER.info(String.format("[RSYNC] reset %s to (%.3f %.3f %.3f) client at (%.3f %.3f %.3f) stance %.2f ground=%s vehicle=%s",
				p.name, x, y, z, m.x, m.y, m.z, m.eyeHeight - m.y, m.onGround, p.vehicle == null ? "-" : p.vehicle.getClass().getSimpleName()));
		} else {
			RetroSync.LOGGER.info(String.format("[RSYNC] teleport %s to (%.3f %.3f %.3f)%s from %s", p.name, x, y, z, m != null ? " during move" : "",
				StackWalker.getInstance().walk(st -> st.skip(2).limit(2).map(f -> f.getMethodName()).toList())));
		}
	}
}
