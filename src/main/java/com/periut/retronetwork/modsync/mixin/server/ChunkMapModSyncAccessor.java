package com.periut.retronetwork.modsync.mixin.server;

import net.minecraft.server.ChunkMap;
import net.minecraft.util.LongObjectHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkMap.class)
public interface ChunkMapModSyncAccessor {
	@Accessor("chunkMapping")
	LongObjectHashMap retronetwork$chunkMapping();
}
