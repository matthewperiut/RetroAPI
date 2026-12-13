package com.periut.retronetwork.chunk.client;

import com.periut.retronetwork.chunk.ChunkChannels;

import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

/** Client half: announces the ack channel (see {@link ChunkChannels}); acks are sent by {@link ChunkAckClient}. */
public final class RetroChunksClient implements com.periut.retroapi.entrypoint.RetroClientModInitializer {

	@Override
	public void initRetroClient() {
		// Test switch: behave like a client without RetroNetwork (no ack channel announced, no acks sent).
		if (ChunkAckClient.SIMULATE_NO_ACK) return;
		// Nothing is sent to the client on it; the listener is what tells the server this client acks.
		ClientPlayNetworking.registerListener(ChunkChannels.ACK, (context, buffer) -> { });
		ClientPlayNetworking.registerListener(ChunkChannels.RESEND, (context, buffer) -> { });
		com.periut.retroapi.event.client.ClientTick.EVENT.register(ChunkResendClient::tick);
	}
}
