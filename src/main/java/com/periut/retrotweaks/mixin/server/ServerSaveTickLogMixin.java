package com.periut.retrotweaks.mixin.server;

import com.periut.retrotweaks.feature.saving.BackgroundSaving;
import com.periut.retrotweaks.feature.saving.SaveTickLog;

import net.minecraft.server.MinecraftServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tick timing for {@link SaveTickLog} ({@code -Dretrotweaks.saveLog}). */
@Mixin(MinecraftServer.class)
public class ServerSaveTickLogMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void retrotweaks$saveTickStart(CallbackInfo ci) {
		if (BackgroundSaving.LOG) SaveTickLog.tickStart();
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void retrotweaks$saveTickEnd(CallbackInfo ci) {
		if (BackgroundSaving.LOG) SaveTickLog.tickEnd();
	}
}
