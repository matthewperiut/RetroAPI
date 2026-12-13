package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.gamemode.debug.FlightBench;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drives {@link FlightBench}; does nothing unless -Dretroapi.flightbench is set. */
@Mixin(Minecraft.class)
public class FlightBenchMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void retroapi$flightBench(CallbackInfo ci) {
		if (FlightBench.ACTIVE) {
			FlightBench.tick((Minecraft) (Object) this);
		}
	}
}
