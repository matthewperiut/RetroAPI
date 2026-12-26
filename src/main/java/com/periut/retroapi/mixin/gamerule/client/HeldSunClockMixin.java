package com.periut.retroapi.mixin.gamerule.client;

import com.periut.retroapi.gamerule.HeldSun;
import com.periut.retroapi.gamerule.RetroGameRules;
import net.minecraft.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A server's client counts the time itself: with {@code doDaylightCycle} off its sun crept on between packets. */
@Mixin(ClientWorld.class)
public class HeldSunClockMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void retroapi$holdSun(CallbackInfo ci) {
		if (!RetroGameRules.getBoolean(RetroGameRules.DO_DAYLIGHT_CYCLE)) {
			((HeldSun) ((ClientWorld) (Object) this).getProperties()).retroapi$holdSun(1L);
		}
	}
}
