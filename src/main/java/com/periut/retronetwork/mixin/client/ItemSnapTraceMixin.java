package com.periut.retronetwork.mixin.client;

import com.periut.retronetwork.debug.NetTrace;

import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Timing log only: how far a dropped item jumps when a server position update lands on it (the client's
 * own simulation versus the server's), logged as {@code SNAP <distance>}.
 */
@Mixin(ClientNetworkHandler.class)
public abstract class ItemSnapTraceMixin {

	@Shadow private Entity getEntity(int id) { throw new AssertionError(); }

	@Unique private double retronetwork$x, retronetwork$y, retronetwork$z;
	@Unique private ItemEntity retronetwork$item;

	@Unique
	private void retronetwork$before(int id) {
		this.retronetwork$item = null;
		if (!NetTrace.enabled) return;
		if (this.getEntity(id) instanceof ItemEntity item) {
			this.retronetwork$item = item;
			this.retronetwork$x = item.x;
			this.retronetwork$y = item.y;
			this.retronetwork$z = item.z;
		}
	}

	@Unique
	private void retronetwork$after() {
		ItemEntity item = this.retronetwork$item;
		if (item == null) return;
		this.retronetwork$item = null;
		double dx = item.x - this.retronetwork$x, dy = item.y - this.retronetwork$y, dz = item.z - this.retronetwork$z;
		NetTrace.log("SNAP", false, "e" + item.id + " " + String.format("%.4f", Math.sqrt(dx * dx + dy * dy + dz * dz))
			+ " age=" + item.itemAge);
	}

	@Inject(method = "onEntity", at = @At("HEAD"))
	private void retronetwork$moveHead(EntityS2CPacket packet, CallbackInfo ci) { this.retronetwork$before(packet.id); }

	@Inject(method = "onEntity", at = @At("TAIL"))
	private void retronetwork$moveTail(EntityS2CPacket packet, CallbackInfo ci) { this.retronetwork$after(); }

	@Inject(method = "onEntityPosition", at = @At("HEAD"))
	private void retronetwork$posHead(EntityPositionS2CPacket packet, CallbackInfo ci) { this.retronetwork$before(packet.id); }

	@Inject(method = "onEntityPosition", at = @At("TAIL"))
	private void retronetwork$posTail(EntityPositionS2CPacket packet, CallbackInfo ci) { this.retronetwork$after(); }
}
