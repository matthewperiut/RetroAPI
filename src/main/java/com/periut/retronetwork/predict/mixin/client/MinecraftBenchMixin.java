package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.debug.PredictBench;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drives {@link PredictBench}; does nothing unless -Dretronetwork.predict.bench is set. */
@Mixin(Minecraft.class)
public class MinecraftBenchMixin {

	@Inject(method = "tick", at = @At("TAIL"))
	private void retronetwork$predictBench(CallbackInfo ci) {
		if (PredictBench.ACTIVE) PredictBench.tick((Minecraft) (Object) this);
	}
}
