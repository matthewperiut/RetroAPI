package com.periut.retronetwork.chunk.mixin.server;

import net.minecraft.network.Connection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Connection.class)
public interface ConnectionChunkAccessor {
	/** Bytes queued and not yet written (vanilla disconnects at 1 MiB). */
	@Accessor("sendQueueSize")
	int retronetwork$getSendQueueSize();
}
