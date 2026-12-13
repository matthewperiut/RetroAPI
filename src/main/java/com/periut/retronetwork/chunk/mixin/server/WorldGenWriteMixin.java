package com.periut.retronetwork.chunk.mixin.server;

import com.periut.retronetwork.chunk.server.ChunkSender;

import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Silent block writes (what world generation uses), recorded only while a decoration is running, so the chunks
 * it touched can be sent again to clients that already have them. Dedicated server only.
 */
@Mixin(World.class)
public abstract class WorldGenWriteMixin {

	@Inject(method = {"setBlockWithoutNotifyingNeighbors(IIII)Z", "setBlockMetaWithoutNotifyingNeighbors(IIII)Z"}, at = @At("HEAD"))
	private void retronetwork$genWrite(int x, int y, int z, int value, CallbackInfoReturnable<Boolean> cir) {
		ChunkSender.worldWrite(x, z);
	}

	@Inject(method = "setBlockWithoutNotifyingNeighbors(IIIII)Z", at = @At("HEAD"))
	private void retronetwork$genWriteMeta(int x, int y, int z, int id, int meta, CallbackInfoReturnable<Boolean> cir) {
		ChunkSender.worldWrite(x, z);
	}
}
