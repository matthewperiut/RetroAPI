package com.periut.retronetwork.chunk.server;

import com.periut.retroapi.entrypoint.RetroServerModInitializer;
import com.periut.retronetwork.chunk.ChunkChannels;

import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

/** Dedicated server half: the ack listener. The sender itself runs from {@code MinecraftServerChunkMixin}. */
public final class RetroChunksServer implements RetroServerModInitializer {

	@Override
	public void initRetroServer() {
		ServerPlayNetworking.registerListener(ChunkChannels.ACK, (context, buffer) -> {
			int count = buffer.readVarInt();
			if (count > 0 && count < 1 << 16) ChunkSender.acked(context.player(), count);
		});
	}
}
