package com.periut.retronetwork.light.mixin.server;

import com.periut.retronetwork.light.server.LightSyncServer;

import net.minecraft.server.MinecraftServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs {@link LightSyncServer} once per tick, after the ChunkMaps flushed this tick's block changes. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerLightMixin {

	@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/PlayerManager;updateAllChunks()V", shift = At.Shift.AFTER))
	private void retronetwork$sendLight(CallbackInfo ci) {
		LightSyncServer.tick((MinecraftServer) (Object) this);
	}
}
