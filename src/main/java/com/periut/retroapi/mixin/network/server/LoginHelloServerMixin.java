package com.periut.retroapi.mixin.network.server;

import com.periut.retroapi.network.RetroWire;
import net.minecraft.network.packet.login.LoginHelloPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Server half of the login handshake described in {@link RetroWire}: the login packet the server
 * sends back carries a {@code retroapi;} token in its (otherwise empty) username field.
 */
@Mixin(LoginHelloPacket.class)
public class LoginHelloServerMixin {
	@Shadow public String username;

	@Inject(method = "<init>(Ljava/lang/String;IJB)V", at = @At("TAIL"))
	private void retroapi$markServer(String name, int protocolVersion, long seed, byte dimension, CallbackInfo ci) {
		this.username = RetroWire.withServerMarker(this.username);
	}
}
