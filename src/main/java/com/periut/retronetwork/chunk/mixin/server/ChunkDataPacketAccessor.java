package com.periut.retronetwork.chunk.mixin.server;

import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkDataS2CPacket.class)
public interface ChunkDataPacketAccessor {
	@Accessor("chunkDataSize")
	void retronetwork$setChunkDataSize(int size);
}
