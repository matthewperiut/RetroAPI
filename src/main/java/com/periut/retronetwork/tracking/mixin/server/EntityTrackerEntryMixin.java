package com.periut.retronetwork.tracking.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retronetwork.tracking.server.PerPlayerTracking;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;
import net.minecraft.server.entity.EntityTrackerEntry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Hooks for {@link PerPlayerTracking}: ridden vehicle interval, per-watcher bases and their position packets. */
@Mixin(EntityTrackerEntry.class)
public abstract class EntityTrackerEntryMixin implements PerPlayerTracking.Entry {

	@Shadow public Entity currentTrackedEntity;
	@Shadow public int trackingFrequency;
	@Shadow public int ticks;
	@Shadow public Set<ServerPlayerEntity> listeners;

	@Unique private final Map<ServerPlayerEntity, int[]> retronetwork$bases = new HashMap<>();
	@Unique private int retronetwork$vanillaFrequency;
	/** The entry's interval before any near tier: vanilla's, or the ridden vehicle interval. */
	@Unique private int retronetwork$frequency;
	@Unique private int retronetwork$near;

	@Override
	public Map<ServerPlayerEntity, int[]> retronetwork$bases() {
		return this.retronetwork$bases;
	}

	@Inject(method = "notifyNewLocation", at = @At("HEAD"))
	private void retronetwork$vehicleInterval(List<PlayerEntity> players, CallbackInfo ci) {
		if (this.retronetwork$vanillaFrequency == 0) this.retronetwork$vanillaFrequency = this.trackingFrequency;
		int f = PerPlayerTracking.vehicleInterval(this.currentTrackedEntity, this.retronetwork$vanillaFrequency);
		int near = f;
		if (PerPlayerTracking.handles(this.currentTrackedEntity)) {
			near = Math.max(1, Math.min(f, PerPlayerTracking.nearInterval.applyAsInt(this.currentTrackedEntity, f)));
		}
		this.retronetwork$frequency = f;
		this.retronetwork$near = near;
		// a near tier faster than the vanilla interval needs the entry to run its update block every tick
		this.trackingFrequency = near < f ? 1 : f;
	}

	/** The spawn packet: the watcher's client now has the entity at its current position. */
	@Inject(method = "updateListener", at = @At(value = "INVOKE", ordinal = 0,
		target = "Lnet/minecraft/server/network/ServerPlayNetworkHandler;sendPacket(Lnet/minecraft/network/packet/Packet;)V"))
	private void retronetwork$spawnBase(ServerPlayerEntity player, CallbackInfo ci) {
		PerPlayerTracking.onSpawn(this.retronetwork$bases, player, this.currentTrackedEntity, this.ticks);
	}

	@WrapOperation(method = "notifyNewLocation", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/entity/EntityTrackerEntry;sendToListeners(Lnet/minecraft/network/packet/Packet;)V"))
	private void retronetwork$perPlayer(EntityTrackerEntry entry, Packet packet, Operation<Void> original) {
		if ((packet instanceof EntityS2CPacket || packet instanceof EntityPositionS2CPacket)
			&& PerPlayerTracking.handles(this.currentTrackedEntity)) {
			PerPlayerTracking.send(this.retronetwork$bases, this.listeners, this.currentTrackedEntity, this.ticks,
				this.retronetwork$frequency, this.retronetwork$near);
		} else {
			original.call(entry, packet);
		}
	}
}
