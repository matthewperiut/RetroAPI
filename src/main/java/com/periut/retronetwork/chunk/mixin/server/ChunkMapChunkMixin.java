package com.periut.retronetwork.chunk.mixin.server;

import com.periut.retronetwork.chunk.server.ChunkSender;
import com.periut.retronetwork.chunk.server.ChunkStats;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.ChunkMap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every block change the server sends to clients passes {@code markBlockForUpdate}: it invalidates chunk
 * snapshots still being compressed. Also times {@code addPlayer}/{@code updatePlayerChunks}, which is where
 * the chunks entering the view are loaded or generated, for the {@code [RCHUNK]} log.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapChunkMixin {

	@Shadow private int dimensionId;

	@Unique private long retronetwork$t0;

	@Inject(method = "markBlockForUpdate", at = @At("HEAD"))
	private void retronetwork$invalidate(int x, int y, int z, CallbackInfo ci) {
		ChunkSender.blockChanged(this.dimensionId, x >> 4, z >> 4);
	}

	@Inject(method = {"addPlayer", "updatePlayerChunks"}, at = @At("HEAD"))
	private void retronetwork$trackStart(ServerPlayerEntity player, CallbackInfo ci) {
		this.retronetwork$t0 = System.nanoTime();
	}

	@Inject(method = {"addPlayer", "updatePlayerChunks"}, at = @At("RETURN"))
	private void retronetwork$trackEnd(ServerPlayerEntity player, CallbackInfo ci) {
		ChunkStats.tracking(System.nanoTime() - this.retronetwork$t0);
	}
}
