package com.periut.retronetwork.light.mixin.client;

import com.periut.retronetwork.light.client.LightPlaceholder;

import net.minecraft.client.world.chunk.MultiplayerChunkCache;
import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link LightPlaceholder}: a chunk made for packet 50 has no data yet. */
@Mixin(MultiplayerChunkCache.class)
public class MultiplayerChunkCachePlaceholderMixin {

	@Inject(method = "loadChunk", at = @At("RETURN"))
	private void retronetwork$placeholder(int chunkX, int chunkZ, CallbackInfoReturnable<Chunk> cir) {
		if (cir.getReturnValue() instanceof LightPlaceholder chunk) chunk.retronetwork$setPlaceholder(true);
	}
}
