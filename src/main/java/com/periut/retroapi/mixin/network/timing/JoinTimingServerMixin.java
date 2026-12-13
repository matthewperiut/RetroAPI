package com.periut.retroapi.mixin.network.timing;

import com.periut.retroapi.network.JoinTiming;

import net.minecraft.network.packet.handshake.HandshakePacket;
import net.minecraft.network.packet.login.LoginHelloPacket;
import net.minecraft.server.network.ServerLoginNetworkHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Server half of {@link JoinTiming}: the login stages, keyed by connection until the name is known. */
@Mixin(ServerLoginNetworkHandler.class)
public class JoinTimingServerMixin {
	@Inject(method = "onHandshake", at = @At("HEAD"))
	private void retroapi$handshake(HandshakePacket packet, CallbackInfo ci) {
		JoinTiming.start(packet.name);
	}

	@Inject(method = "onHello", at = @At("HEAD"))
	private void retroapi$hello(LoginHelloPacket packet, CallbackInfo ci) {
		JoinTiming.mark(packet.username, "login packet");
	}

	@Inject(method = "accept", at = @At("HEAD"))
	private void retroapi$accept(LoginHelloPacket packet, CallbackInfo ci) {
		JoinTiming.mark(packet.username, "accept start");
	}

	@Inject(method = "accept", at = @At("TAIL"))
	private void retroapi$accepted(LoginHelloPacket packet, CallbackInfo ci) {
		JoinTiming.mark(packet.username, "accept done (login, spawn, teleport queued)");
	}
}
