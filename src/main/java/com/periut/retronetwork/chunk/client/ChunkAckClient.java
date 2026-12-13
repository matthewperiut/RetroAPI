package com.periut.retronetwork.chunk.client;

import com.periut.retronetwork.chunk.ChunkChannels;
import com.periut.retronetwork.chunk.ChunkConfig;
import com.periut.retronetwork.chunk.debug.ChunkBench;

import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

/**
 * Tells the server how many full chunks this client has applied, so a RetroNetwork server keeps only a
 * bounded number in flight (see {@code ChunkSender}). Counts are deltas; the ones applied before the channel
 * is ready (at join) are carried until it is.
 */
public final class ChunkAckClient {

	private ChunkAckClient() {}

	static final boolean SIMULATE_NO_ACK = Boolean.getBoolean("retronetwork.chunk.simulateNoAck");

	private static ClientNetworkHandler handler;
	private static int unsent;

	/** Main thread, after a chunk packet was applied. */
	public static void onChunk(ClientNetworkHandler from, ChunkDataS2CPacket packet) {
		if (packet.sizeX != 16 || packet.sizeY != 128 || packet.sizeZ != 16 || packet.y != 0) return;
		if (from != handler) {
			handler = from;
			unsent = 0;
		}
		if (ChunkBench.ACTIVE) ChunkBench.chunkArrived(packet.x >> 4, packet.z >> 4);
		unsent++;
		if (SIMULATE_NO_ACK || !ChunkConfig.on(ChunkConfig.CLIENT.acks) || !ClientPlayNetworking.isPlayReady(ChunkChannels.ACK)) return;
		final int count = unsent;
		unsent = 0;
		ClientPlayNetworking.send(ChunkChannels.ACK, buffer -> buffer.writeVarInt(count));
	}
}
