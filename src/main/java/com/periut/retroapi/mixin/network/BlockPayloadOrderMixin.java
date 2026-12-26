package com.periut.retroapi.mixin.network;

import com.periut.retroapi.network.RetroAPINetworking;
import net.minecraft.network.packet.Packet;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.ornithemc.osl.networking.impl.access.CustomPayloadPacketAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Payloads about blocks go in the same (world packet) queue as chunk data and block changes, as vanilla's sign text
 * does. From the ordinary queue they arrived before the block or chunk they follow, which then wrote older data over
 * them or dropped them: a clad block came up bare, light went stale. See {@link RetroAPINetworking#BEHIND_BLOCKS}.
 */
@Mixin(ServerPlayNetworkHandler.class)
public class BlockPayloadOrderMixin {

	@Inject(method = "sendPacket", at = @At("HEAD"))
	private void retroapi$behindBlocks(Packet packet, CallbackInfo ci) {
		if (packet instanceof CustomPayloadPacketAccess payload
			&& RetroAPINetworking.BEHIND_BLOCKS.contains(payload.osl$networking$getChannel())) {
			packet.worldPacket = true;
		}
	}
}
