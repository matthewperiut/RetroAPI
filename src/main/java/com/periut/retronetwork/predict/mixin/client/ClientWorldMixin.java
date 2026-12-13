package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.BlockPredictions;
import com.periut.retronetwork.predict.client.PredictClient;

import net.minecraft.entity.Entity;
import net.minecraft.world.ClientWorld;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Where predicted blocks meet the server. Every server block write (BlockUpdate, ChunkDelta, chunk data)
 * calls clearBlockResets; every client-made write goes through the setBlock overrides. Observes only, apart from setting a spawned entity's last-tick position.
 */
@Mixin(ClientWorld.class)
public class ClientWorldMixin {

	@Inject(method = "clearBlockResets", at = @At("HEAD"))
	private void retronetwork$serverWrite(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, CallbackInfo ci) {
		BlockPredictions.onServerWrite(minX, minY, minZ, maxX, maxY, maxZ);
	}

	@Inject(method = "setBlockWithoutNotifyingNeighbors(IIIII)Z", at = @At("HEAD"))
	private void retronetwork$localWrite(int x, int y, int z, int blockId, int meta, CallbackInfoReturnable<Boolean> cir) {
		BlockPredictions.onLocalWrite(x, y, z);
	}

	@Inject(method = "setBlockWithoutNotifyingNeighbors(IIII)Z", at = @At("HEAD"))
	private void retronetwork$localWrite(int x, int y, int z, int blockId, CallbackInfoReturnable<Boolean> cir) {
		BlockPredictions.onLocalWrite(x, y, z);
	}

	/**
	 * A server spawn can be applied between ticks; until the entity's first tick sets its last-tick position the
	 * renderer would interpolate from 0,0,0, so a new item streaked up from below for a frame or two.
	 */
	@Inject(method = "forceEntity", at = @At("HEAD"))
	private void retronetwork$noSpawnStreak(int id, Entity entity, CallbackInfo ci) {
		entity.lastTickX = entity.x;
		entity.lastTickY = entity.y;
		entity.lastTickZ = entity.z;
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void retronetwork$predictTick(CallbackInfo ci) {
		PredictClient.onWorldTick((ClientWorld) (Object) this);
	}
}
