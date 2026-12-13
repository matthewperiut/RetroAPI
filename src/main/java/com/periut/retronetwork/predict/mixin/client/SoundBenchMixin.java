package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.debug.PredictBench;

import net.minecraft.client.sound.SoundManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bench only: every positioned sound asked for (before RetroTweaks' duplicate merge, which the script applies) ({@code [PBENCH] SND id}). */
@Mixin(SoundManager.class)
public class SoundBenchMixin {

	@Inject(method = "playSound(Ljava/lang/String;FFFFF)V", at = @At("HEAD"))
	private void retronetwork$benchSound(String id, float x, float y, float z, float volume, float pitch, CallbackInfo ci) {
		if (PredictBench.ACTIVE && id != null && id.startsWith("mob.")) PredictBench.log(String.format(java.util.Locale.ROOT, "SND %s %d %.2f %.2f %.2f %.2f", id, System.nanoTime() / 1000L, x, y, z, volume));
	}
}
