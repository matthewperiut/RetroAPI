package com.periut.retroapi.mixin.network.server;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.network.RetroWire;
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

	@Inject(method = "accept", at = @At("HEAD"), cancellable = true)
	private void retroapi$requireRetroApiClient(LoginHelloPacket packet, CallbackInfo ci) {
		if (RetroWire.hasClientMarker(packet.worldSeed)) return;
		RetroAPI.LOGGER.info("Refusing {}: client does not have RetroAPI", packet.username);
		this.disconnect(RetroWire.missingModMessage());
		ci.cancel();
	}
}
