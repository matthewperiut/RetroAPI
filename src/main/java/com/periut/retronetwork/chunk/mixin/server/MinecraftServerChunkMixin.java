package com.periut.retronetwork.chunk.mixin.server;

import com.periut.retronetwork.chunk.server.ChunkSender;
import com.periut.retronetwork.chunk.server.ChunkStats;

import net.minecraft.server.MinecraftServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs {@link ChunkSender} once per tick, right after the ChunkMaps flushed this tick's block changes. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerChunkMixin {

	@Inject(method = "tick", at = @At("HEAD"))
	private void retronetwork$tickStart(CallbackInfo ci) {
		ChunkStats.tickStart();
	}

	@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/PlayerManager;updateAllChunks()V", shift = At.Shift.AFTER))
	private void retronetwork$sendChunks(CallbackInfo ci) {
		ChunkSender.tick((MinecraftServer) (Object) this);
	}

	/** Same spot as Transport's between-tick packet drain: the run loop's wake-up, before the tick check. */
	@Inject(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/ServerWorld;canSkipNight()Z"))
	private void retronetwork$completeChunks(CallbackInfo ci) {
		ChunkSender.betweenTicks();
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void retronetwork$tickEnd(CallbackInfo ci) {
		ChunkStats.tickEnd();
	}
}
