package com.periut.retrotweaks.mixin.world;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every block read in singleplayer goes through {@code getChunk}, which boxes a key and probes a hash
 * map. Reads come in runs on one chunk, so remembering the last answer skips nearly all of them.
 * {@code tick} is the only place a chunk leaves the map, so the memory is dropped there.
 */
@Mixin(ChunkCache.class)
public class ChunkCacheLastChunkMixin {

	@Unique private Chunk retrotweaks$last;

	@WrapMethod(method = "getChunk")
	private Chunk retrotweaks$lastChunk(int x, int z, Operation<Chunk> original) {
		Chunk chunk = this.retrotweaks$last;
		if (chunk == null || chunk.x != x || chunk.z != z) {
			chunk = original.call(x, z);
			this.retrotweaks$last = chunk;
		}
		return chunk;
	}

	@WrapMethod(method = "isChunkLoaded")
	private boolean retrotweaks$lastChunkLoaded(int x, int z, Operation<Boolean> original) {
		Chunk chunk = this.retrotweaks$last;
		return chunk != null && chunk.x == x && chunk.z == z || original.call(x, z);
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void retrotweaks$forgetLast(CallbackInfoReturnable<Boolean> cir) {
		this.retrotweaks$last = null;
	}
}
