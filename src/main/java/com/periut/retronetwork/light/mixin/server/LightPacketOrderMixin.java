package com.periut.retronetwork.light.mixin.server;

import com.periut.retronetwork.light.server.LightSyncServer;

import net.minecraft.network.packet.Packet;
import net.minecraft.server.network.ServerPlayNetworkHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Light payloads go in the same (world packet) queue as chunk data and block changes: see {@link LightSyncServer#SENDING}. */
@Mixin(ServerPlayNetworkHandler.class)
public class LightPacketOrderMixin {

	@Inject(method = "sendPacket", at = @At("HEAD"))
	private void retronetwork$lightInOrder(Packet packet, CallbackInfo ci) {
		if (LightSyncServer.SENDING) packet.worldPacket = true;
	}
}
