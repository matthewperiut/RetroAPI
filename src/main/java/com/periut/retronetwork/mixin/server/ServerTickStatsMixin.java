package com.periut.retronetwork.mixin.server;

import com.periut.retronetwork.stats.server.ServerTickStats;

import net.minecraft.server.MinecraftServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Times each server tick for the lag display ({@link ServerTickStats}). Observes only. */
@Mixin(MinecraftServer.class)
public abstract class ServerTickStatsMixin {

	@Inject(method = "tick", at = @At("HEAD"))
	private void retronetwork$statsTickStart(CallbackInfo ci) {
		ServerTickStats.tickStart();
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void retronetwork$statsTickEnd(CallbackInfo ci) {
		ServerTickStats.tickEnd();
	}
}
