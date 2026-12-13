package com.periut.retronetwork.chunk.mixin.client;

import com.periut.retronetwork.chunk.client.ChunkAckClient;
import com.periut.retronetwork.chunk.debug.ChunkBench;

import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkStatusUpdateS2CPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientNetworkHandler.class)
public abstract class ClientChunkAckMixin {

	@Inject(method = "handleChunkData", at = @At("TAIL"))
	private void retronetwork$ackChunk(ChunkDataS2CPacket packet, CallbackInfo ci) {
		ChunkAckClient.onChunk((ClientNetworkHandler) (Object) this, packet);
	}

	@Inject(method = "onChunkStatusUpdate", at = @At("HEAD"))
	private void retronetwork$benchUnload(ChunkStatusUpdateS2CPacket packet, CallbackInfo ci) {
		if (ChunkBench.ACTIVE && !packet.load) ChunkBench.chunkUnloaded(packet.x, packet.z);
	}
}
