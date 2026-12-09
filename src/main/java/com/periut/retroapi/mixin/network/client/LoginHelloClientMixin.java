package com.periut.retroapi.mixin.network.client;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.network.RetroWire;
import net.minecraft.network.packet.login.LoginHelloPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client half of the login handshake described in {@link RetroWire}.
 *
 * <p>Client-only config list: on a client this packet is only ever built to be SENT (the two-arg
 * constructor) and only ever READ when it comes back from the server, so neither hook can see the
 * other direction.
 */
@Mixin(LoginHelloPacket.class)
public class LoginHelloClientMixin {
	@Shadow public String username;
	@Shadow public long worldSeed;

	/** Tells the server this client speaks RetroAPI's extended packets (vanilla servers ignore the seed). */
	@Inject(method = "<init>(Ljava/lang/String;I)V", at = @At("TAIL"))
	private void retroapi$markClient(String name, int protocolVersion, CallbackInfo ci) {
		this.worldSeed |= RetroWire.CLIENT_MASK;
		if (!RetroWire.isConventionalUsername(name)) {
			// Not changed here: the name is the player's identity (save file, ops list). Many servers
			// (CraftBukkit, Project Poseidon) kick it with "your username is invalid", so say why.
			RetroAPI.LOGGER.warn("Logging in as \"{}\": most beta servers only accept 1-16 characters from "
				+ "[A-Za-z0-9_] and may refuse this name. It comes from the launcher (--username / the "
				+ "account or offline name).", name);
		}
	}

	/** Reads the server's marker: decides whether every later packet is read in the extended format. */
	@Inject(method = "read", at = @At("TAIL"))
	private void retroapi$detectServer(CallbackInfo ci) {
		boolean extended = RetroWire.hasServerMarker(this.username);
		RetroWire.setServerExtended(extended);
		RetroAPI.LOGGER.info("Server {} RetroAPI: reading {} packets", extended ? "runs" : "does not run",
			extended ? "extended" : "vanilla");
	}
}
