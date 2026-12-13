package com.periut.retroapi.mixin.network.timing;

import com.periut.retroapi.network.JoinTiming;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.network.packet.handshake.HandshakePacket;
import net.minecraft.network.packet.login.LoginHelloPacket;
import net.minecraft.network.packet.play.PlayerMovePacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Client half of {@link JoinTiming}. */
@Mixin(ClientNetworkHandler.class)
public class JoinTimingClientMixin {
	@Unique private int retroapi$chunks;
	@Unique private boolean retroapi$playing;

	@Inject(method = "<init>(Lnet/minecraft/client/Minecraft;Ljava/lang/String;I)V", at = @At("TAIL"))
	private void retroapi$connected(Minecraft minecraft, String address, int port, CallbackInfo ci) {
		JoinTiming.mark("client", "tcp connected");
	}

	@Inject(method = "onHandshake", at = @At("HEAD"))
	private void retroapi$handshake(HandshakePacket packet, CallbackInfo ci) {
		JoinTiming.mark("client", "handshake reply");
	}

	@Inject(method = "onHello", at = @At("HEAD"))
	private void retroapi$hello(LoginHelloPacket packet, CallbackInfo ci) {
		JoinTiming.mark("client", "login accepted");
	}

	@Inject(method = "onHello", at = @At("TAIL"))
	private void retroapi$helloDone(LoginHelloPacket packet, CallbackInfo ci) {
		JoinTiming.mark("client", "client world created");
	}

	@Inject(method = "handleChunkData", at = @At("HEAD"))
	private void retroapi$chunk(ChunkDataS2CPacket packet, CallbackInfo ci) {
		if (++this.retroapi$chunks == 1) {
			JoinTiming.mark("client", "first chunk");
		} else if (this.retroapi$chunks == 100) {
			JoinTiming.mark("client", "100 chunks");
		}
	}

	@Inject(method = "onPlayerMove", at = @At("TAIL"))
	private void retroapi$playing(PlayerMovePacket packet, CallbackInfo ci) {
		if (!this.retroapi$playing) {
			this.retroapi$playing = true;
			JoinTiming.mark("client", "PLAYING (terrain screen closed), " + this.retroapi$chunks + " chunks so far");
		}
	}
}
