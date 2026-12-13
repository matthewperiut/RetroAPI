package com.periut.retrotweaks.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.feature.threading.ServerChunkQueue;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.world.chunk.ServerChunkCache;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * The {@code ChunkMap} side of {@link ServerChunkQueue}: a chunk entering a player's view is queued instead of
 * loaded on the spot, and stays off the player's send list until it is loaded.
 */
@Mixin(targets = "net.minecraft.server.ChunkMap$TrackedChunk")
public abstract class TrackedChunkQueueMixin {

	@Shadow private ChunkPos chunkPos;

	/** The cache this chunk belongs to, learnt from the constructor's own load call. */
	@Unique private ServerChunkQueue retrotweaks$queue;

	@WrapOperation(method = "<init>", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/world/chunk/ServerChunkCache;loadChunk(II)Lnet/minecraft/world/chunk/Chunk;"))
	private Chunk retrotweaks$deferLoad(ServerChunkCache cache, int x, int z, Operation<Chunk> original) {
		this.retrotweaks$queue = ((ServerChunkQueue.Host) cache).retrotweaks$chunkQueue();
		if (this.retrotweaks$queue.defer(x, z)) {
			return null; // vanilla ignores the result
		}
		return original.call(cache, x, z);
	}

	/** {@code player.pendingChunkUpdates.add(chunkPos)}: held back while the chunk is still queued. */
	@WrapOperation(method = "addPlayer", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 1, remap = false))
	private boolean retrotweaks$holdSend(List<Object> pending, Object pos, Operation<Boolean> original, ServerPlayerEntity player) {
		if (this.retrotweaks$queue != null && pending == (Object) player.pendingChunkUpdates
			&& this.retrotweaks$queue.hold(player, this.chunkPos)) {
			return true;
		}
		return original.call(pending, pos);
	}

	@Inject(method = "removePlayer", at = @At("HEAD"))
	private void retrotweaks$unhold(ServerPlayerEntity player, CallbackInfo ci) {
		if (this.retrotweaks$queue != null) {
			this.retrotweaks$queue.release(player, this.chunkPos);
		}
	}
}
