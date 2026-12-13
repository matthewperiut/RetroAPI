package com.periut.retronetwork.modsync.mixin.server;

import net.minecraft.server.ChunkMap;
import net.minecraft.server.PlayerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PlayerManager.class)
public interface PlayerManagerModSyncInvoker {
	@Invoker("getChunkMap")
	ChunkMap retronetwork$getChunkMap(int dimensionId);
}
