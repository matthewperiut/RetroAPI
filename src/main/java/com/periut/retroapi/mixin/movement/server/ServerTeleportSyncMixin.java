package com.periut.retroapi.mixin.movement.server;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.play.PlayerMovePacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Server-side teleports that only set the player's position (mod teleporters, rings, anything calling
 * {@code setPosition} on a ServerPlayerEntity) never told the client. The client kept sending moves from
 * its old spot, so vanilla's move check saw a jump: "moved wrongly" (snapping back and forth) or, past
 * 10 blocks, a "moved too quickly" kick.
 *
 * <p>One place for every teleport: when a move packet arrives and the server's position is no longer where
 * the last accepted move (or {@code teleport}) left it, the server moved the player itself. Send the new
 * position through vanilla {@code teleport}, which skips the move checks until the client confirms it, and
 * drop this stale packet. Ordinary movement still goes through the full check: between two packets nothing
 * but the server can change the position.
 */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerTeleportSyncMixin {
	@Shadow private ServerPlayerEntity player;
	@Shadow private net.minecraft.server.MinecraftServer server;

	@Shadow public abstract void teleport(double x, double y, double z, float yaw, float pitch);

	@Unique private double retroapi$ackX = Double.NaN, retroapi$ackY, retroapi$ackZ;
	@Unique private ServerPlayerEntity retroapi$ackPlayer;

	@Inject(method = "onPlayerMove", at = @At("HEAD"), cancellable = true)
	private void retroapi$syncServerTeleport(PlayerMovePacket packet, CallbackInfo ci) {
		ServerPlayerEntity p = this.player;
		// Also while a teleport is unconfirmed: a second server move then would otherwise be undone by vanilla (it
		// pins the player to the old target) and the confirming packet would read as a jump to the new spot.
		if (p != this.retroapi$ackPlayer || Double.isNaN(this.retroapi$ackX)
				|| p.vehicle != null || p.isSleeping()) {
			return;
		}
		// Got out of a vehicle since the last ack, without a teleport (RetroNetwork sync drops vanilla's): the client
		// got out on its own copy of the vehicle, a tick or more behind, so its spot differs from the server's by up
		// to a block or two. Not a server teleport: leave that spot to the ordinary move check (which still corrects
		// a spot inside blocks). Further than 4 blocks is handled as below.
		if (this.retroapi$ackRiding && packet.y == -999.0) return;   // a riding packet still in flight: vanilla ignores its position
		if (this.retroapi$ackRiding && packet.changePosition) {
			double cx = packet.x - p.x, cz = packet.z - p.z;
			if (cx * cx + cz * cz < 16.0) {
				this.retroapi$ack();
				return;
			}
		}
		double dx = p.x - this.retroapi$ackX, dy = p.y - this.retroapi$ackY, dz = p.z - this.retroapi$ackZ;
		if (dx * dx + dy * dy + dz * dz > 1.0) {   // more than a block: not a piston nudge, a teleport
			// A teleport is not a fall: without this, fall distance gathered before (or between) teleports
			// landed all at once afterwards. Only here, not in teleport(): that is also the rubber-band correction.
			((com.periut.retroapi.mixin.commands.access.EntityAccessor) p).spc$setFallDistance(0.0F);
			this.teleport(p.x, p.y, p.z, p.yaw, p.pitch);
			// Send the chunks there now: vanilla only does it on a confirmed move, and a client standing in chunks
			// it does not have stops ticking, so it would never confirm.
			this.server.playerManager.updatePlayerChunks(p);
			ci.cancel();
		}
	}

	@Inject(method = "onPlayerMove", at = @At("RETURN"))
	private void retroapi$ackMove(PlayerMovePacket packet, CallbackInfo ci) {
		this.retroapi$ack();
	}

	@Inject(method = "teleport", at = @At("TAIL"))
	private void retroapi$ackTeleport(double x, double y, double z, float yaw, float pitch, CallbackInfo ci) {
		this.retroapi$ack();
	}

	@Unique
	private void retroapi$ack() {
		this.retroapi$ackPlayer = this.player;
		this.retroapi$ackX = this.player.x;
		this.retroapi$ackY = this.player.y;
		this.retroapi$ackZ = this.player.z;
		this.retroapi$ackRiding = this.player.vehicle != null;
	}

	@Unique private boolean retroapi$ackRiding;
}
