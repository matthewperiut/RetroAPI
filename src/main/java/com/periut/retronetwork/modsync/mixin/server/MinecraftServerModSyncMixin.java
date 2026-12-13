package com.periut.retronetwork.modsync.mixin.server;

import com.periut.retronetwork.modsync.server.BlockEntitySyncQueue;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sends the tick's queued block entity syncs right after the tick's block changes went out. */
@Mixin(MinecraftServer.class)
public class MinecraftServerModSyncMixin {
	@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/PlayerManager;updateAllChunks()V", shift = At.Shift.AFTER))
	private void retronetwork$flushBlockEntitySync(CallbackInfo ci) {
		BlockEntitySyncQueue.flush((MinecraftServer) (Object) this);
	}
}
