package com.periut.retroapi.mixin.world;

import com.periut.retroapi.world.ChunkKeyMap;
import java.util.Map;
import net.minecraft.server.world.chunk.ServerChunkCache;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The chunk map's Integer keys all collide in a HashMap; see {@link ChunkKeyMap}. */
@Mixin(ServerChunkCache.class)
public class ServerChunkCacheMapMixin {
	@Shadow private Map<Integer, Chunk> chunksByPos;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void retroapi$fastChunkMap(CallbackInfo ci) {
		ChunkKeyMap<Chunk> map = new ChunkKeyMap<>();
		map.putAll(this.chunksByPos);
		this.chunksByPos = map;
	}
}
