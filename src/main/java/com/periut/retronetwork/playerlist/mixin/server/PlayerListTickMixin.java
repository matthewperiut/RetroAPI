package com.periut.retronetwork.playerlist.mixin.server;

import com.periut.retronetwork.playerlist.server.PlayerListServer;

import net.minecraft.server.MinecraftServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drives the Tab list's probes and updates once per server tick. Observes only. */
@Mixin(MinecraftServer.class)
public abstract class PlayerListTickMixin {

	@Inject(method = "tick", at = @At("RETURN"))
	private void retronetwork$playerList(CallbackInfo ci) {
		PlayerListServer.tick((MinecraftServer) (Object) this);
	}
}
