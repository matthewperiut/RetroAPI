package com.periut.retronetwork.predict.mixin.client;

import com.periut.retroapi.storage.RetroBlockData;
import com.periut.retronetwork.predict.client.BlockPredictions;

import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A RetroBlockData value from the server counts as the server's word on that position. Observes only. */
@Mixin(value = RetroBlockData.class, remap = false)
public class ServerBlockDataSyncMixin {

	@Inject(method = "applySynced", at = @At("HEAD"))
	private static void retronetwork$blockDataSynced(World world, int x, int y, int z, String key, int value, CallbackInfo ci) {
		BlockPredictions.onBlockDataSync(x, y, z);
	}
}
