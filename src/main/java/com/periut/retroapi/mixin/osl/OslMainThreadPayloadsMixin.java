package com.periut.retroapi.mixin.osl;

import net.minecraft.network.NetworkHandler;
import net.minecraft.network.packet.Packet;
import net.ornithemc.osl.networking.impl.HandshakePayload;
import net.ornithemc.osl.networking.impl.access.CustomPayloadPacketAccess;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * OSL runs every registered custom payload listener straight on the connection's read thread unless the
 * listener calls {@code ensureOnMainThread()}. Almost no ported mod does (IC2 GUI buttons, EE2 keys, BC
 * actions, RP GUI events, CC, Clad Blocks picker...), so their handlers changed inventories and block
 * entities while the server/client tick was running: CMEs and lost or duplicated items. Beta processes
 * every vanilla packet on the main thread from the connection's queue; custom payloads now go there too
 * (in arrival order). Only OSL's own handshake keeps its asynchronous handling.
 */
@Mixin(targets = "net.ornithemc.osl.networking.impl.Connections", remap = false)
public class OslMainThreadPayloadsMixin {
	@Inject(method = "handleAsyncPacket", at = @At("HEAD"), cancellable = true)
	private static void retroapi$payloadsOnMainThread(Packet packet, NetworkHandler listener, CallbackInfoReturnable<Boolean> cir) {
		if (packet instanceof CustomPayloadPacketAccess p && !HandshakePayload.CHANNEL.equals(p.osl$networking$getChannel())) {
			cir.setReturnValue(false);
		}
	}
}
