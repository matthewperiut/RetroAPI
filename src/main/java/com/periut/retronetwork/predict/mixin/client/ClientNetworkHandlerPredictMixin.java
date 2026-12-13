package com.periut.retronetwork.predict.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retronetwork.predict.client.DropPredictions;

import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.ItemEntity;
import com.periut.retronetwork.predict.client.GhostEntities;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.ItemEntitySpawnS2CPacket;
import net.minecraft.world.ClientWorld;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hands a predicted drop's, projectile's or vehicle's ghost over to the server's entity as it spawns. */
@Mixin(ClientNetworkHandler.class)
public class ClientNetworkHandlerPredictMixin {

	@Shadow private ClientWorld world;
	@Shadow private net.minecraft.client.Minecraft minecraft;

	/** Bench only (combat suite): log the local player's knockback and health packets. */
	@Inject(method = "onEntityVelocityUpdate", at = @At("TAIL"))
	private void retronetwork$benchVelocity(net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket packet, CallbackInfo ci) {
		if (com.periut.retronetwork.predict.debug.PredictBench.ACTIVE && this.minecraft.player != null && packet.id == this.minecraft.player.id) {
			com.periut.retronetwork.predict.debug.PredictBenchCombat.onOwnVelocity(this.minecraft);
		}
	}

	@Inject(method = "onHealthUpdate", at = @At("HEAD"))
	private void retronetwork$benchHealth(net.minecraft.network.packet.s2c.play.HealthUpdateS2CPacket packet, CallbackInfo ci) {
		if (com.periut.retronetwork.predict.debug.PredictBench.ACTIVE && this.minecraft.player != null) {
			com.periut.retronetwork.predict.RetroPredict.LOGGER.info("[PBENCH] t" + com.periut.retronetwork.predict.client.PredictClient.tickNow()
				+ " HEALTH " + this.minecraft.player.health + "->" + packet.health + " hurtTime=" + this.minecraft.player.hurtTime);
		}
	}

	@Inject(method = "onItemEntitySpawn", at = @At("TAIL"))
	private void retronetwork$handOffDrop(ItemEntitySpawnS2CPacket packet, CallbackInfo ci, @Local ItemEntity entity) {
		DropPredictions.onItemSpawn(this.world, entity, packet.id, packet.x / 32.0, packet.y / 32.0, packet.z / 32.0);
	}

	@Inject(method = "onEntitySpawn", at = @At("TAIL"))
	private void retronetwork$handOffGhost(EntitySpawnS2CPacket packet, CallbackInfo ci) {
		GhostEntities.onEntitySpawn(this.world, packet.id, packet.entityType, packet.entityData,
			packet.x / 32.0, packet.y / 32.0, packet.z / 32.0);
	}
}
