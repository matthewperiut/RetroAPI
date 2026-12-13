package com.periut.retronetwork.chunk.mixin.server;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retronetwork.chunk.ChunkConfig;
import com.periut.retronetwork.chunk.server.ChunkSender;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.ChunkPos;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(targets = "net.minecraft.server.ChunkMap$TrackedChunk")
public abstract class TrackedChunkMixin {

	@Shadow private List<ServerPlayerEntity> players;
	@Shadow private ChunkPos chunkPos;

	/** The player was told to load this chunk: generation writing into it later sends it again (ChunkSender.decorated). */
	@Inject(method = "addPlayer", at = @At("TAIL"))
	private void retronetwork$track(ServerPlayerEntity player, CallbackInfo ci) {
		ChunkSender.chunkTracked(player, this.chunkPos);
	}

	/** A chunk leaving a player's view: a snapshot of it still compressing must not reach that client. */
	@Inject(method = "removePlayer", at = @At("HEAD"))
	private void retronetwork$untrack(ServerPlayerEntity player, CallbackInfo ci) {
		if (this.players.contains(player)) ChunkSender.chunkUntracked(player, this.chunkPos);
	}

	/**
	 * Block changes (packets 51 region, 52, 53) and block entity updates for a chunk the player has been told
	 * to load (packet 50) but whose data is still queued are not sent. Vanilla sends them, and the client
	 * writes them into the empty column it made for packet 50. A region packet also carries the column's
	 * RetroAPI blocks, so the client got every modded ore of an unsent column over air with sky light 15, set
	 * its height map from them, and relit the whole column: the half a million light updates a fast flight
	 * queued. The column's data is read when it is sent, so it already holds every change held back here (a
	 * snapshot still compressing goes stale on the change and is taken again).
	 */
	@ModifyExpressionValue(method = "sendPacketToPlayers", at = @At(value = "INVOKE",
		target = "Ljava/util/Set;contains(Ljava/lang/Object;)Z", remap = false))
	private boolean retronetwork$holdUntilSent(boolean active, @Local ServerPlayerEntity player) {
		return active && !(ChunkConfig.on(ChunkConfig.SERVER.holdUnsentUpdates)
			&& (player.pendingChunkUpdates.contains(this.chunkPos) || ChunkSender.inFlight(player, this.chunkPos)));
	}
}
