package com.periut.retronetwork.predict.mixin.client;

import com.periut.retroapi.register.blockentity.BlockEntitySyncCodec;
import com.periut.retronetwork.predict.client.BlockPredictions;

import net.minecraft.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A synced block entity from the server counts as the server's word on that position. Observes only. */
@Mixin(value = BlockEntitySyncCodec.class, remap = false)
public class ServerDataSyncMixin {

	@Inject(method = "decode", at = @At("HEAD"))
	private static void retronetwork$blockEntitySynced(BlockEntity blockEntity, byte[] data, CallbackInfo ci) {
		if (blockEntity != null && blockEntity.world != null && blockEntity.world.isRemote) {
			BlockPredictions.onBlockEntitySync(blockEntity.x, blockEntity.y, blockEntity.z);
		}
	}
}
