package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.periut.retrotweaks.feature.light.PendingLight;

import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkCache;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link PendingLight}: singleplayer's chunk cache marks the chunks it generates. */
@Mixin(ChunkCache.class)
public class ChunkCachePendingLightMixin {

	@ModifyExpressionValue(method = "loadChunk", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/chunk/ChunkSource;getChunk(II)Lnet/minecraft/world/chunk/Chunk;"))
	private Chunk retrotweaks$markGenerated(Chunk chunk) {
		if (chunk instanceof PendingLight pending) {
			pending.retrotweaks$generated();
		}
		return chunk;
	}
}
