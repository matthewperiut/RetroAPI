package com.periut.retroapi.mixin.world;

import com.periut.retroapi.world.ChunkKeyMap;
import java.util.Map;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Singleplayer's chunk map: same Integer-key collisions as the server's; see {@link ChunkKeyMap}. */
@Mixin(ChunkCache.class)
public class ChunkCacheMapMixin {
	@Shadow private Map<Integer, Chunk> chunkByPos;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void retroapi$fastChunkMap(CallbackInfo ci) {
		ChunkKeyMap<Chunk> map = new ChunkKeyMap<>();
		map.putAll(this.chunkByPos);
		this.chunkByPos = map;
	}
}
