package com.periut.retronetwork.modsync.mixin.server;

import net.minecraft.entity.player.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(targets = "net.minecraft.server.ChunkMap$TrackedChunk")
public interface TrackedChunkModSyncAccessor {
	@Accessor("players")
	List<ServerPlayerEntity> retronetwork$players();
}
