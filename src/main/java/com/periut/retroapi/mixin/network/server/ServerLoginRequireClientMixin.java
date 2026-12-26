package com.periut.retroapi.mixin.network.server;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.network.RetroWire;
import com.periut.retroapi.server.RetroAPIServer;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.login.LoginHelloPacket;
import net.minecraft.server.network.ServerLoginNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Turns away a client without RetroAPI before the first extended packet is sent to it (see
 * {@link RetroWire}). Without this it joins, then reads RetroAPI's widened packets as vanilla ones
 * and drops with an unexplained "Bad packet id" / end-of-stream.
 *
 * <p>On {@code accept}, which both the offline path and the online (session server) path end in,
 * so it holds whichever mod takes over {@code onHello}.
 */
@Mixin(ServerLoginNetworkHandler.class)
public abstract class ServerLoginRequireClientMixin {
	@Shadow public abstract void disconnect(String reason);
	@Shadow public net.minecraft.network.Connection connection;

	@Inject(method = "accept", at = @At("HEAD"), cancellable = true)
	private void retroapi$requireRetroApiClient(LoginHelloPacket packet, CallbackInfo ci) {
		if (RetroWire.hasClientMarker(packet.worldSeed)) return;
		((com.periut.retroapi.network.VanillaPeer) this.connection).retroapi$setVanilla();
		String refusal = RetroWire.vanillaRefusal();
		if (refusal == null) return;
		RetroAPI.LOGGER.info("Refusing {}: client does not have RetroAPI", packet.username);
		this.disconnect(refusal);
		ci.cancel();
	}

	@Inject(method = "accept", at = @At(value = "INVOKE", ordinal = 0, shift = At.Shift.AFTER,
		target = "Lnet/minecraft/server/network/ServerPlayNetworkHandler;sendPacket(Lnet/minecraft/network/packet/Packet;)V"))
	private void retroapi$sendIds(LoginHelloPacket packet, CallbackInfo ci, @Local ServerPlayerEntity player) {
		if (RetroWire.hasClientMarker(packet.worldSeed)) RetroAPIServer.sendIds(player);
	}
}
