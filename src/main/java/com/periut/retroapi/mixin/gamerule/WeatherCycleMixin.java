package com.periut.retroapi.mixin.gamerule;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.periut.retroapi.gamerule.RetroGameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code doWeatherCycle}: the weather stops changing on its own and stays however it is.
 *
 * <p>Only the automatic cycle is frozen; {@code /weather} still sets it, exactly as in modern. So the
 * timers and the flips they cause are held, while the rest of the method still fades the rain and
 * thunder in or out toward whatever is set.
 */
@Mixin(World.class)
public class WeatherCycleMixin {

	@WrapWithCondition(method = "updateWeatherCycles", at = {
		@At(value = "INVOKE", target = "Lnet/minecraft/world/WorldProperties;setRainTime(I)V"),
		@At(value = "INVOKE", target = "Lnet/minecraft/world/WorldProperties;setThunderTime(I)V")})
	private boolean retroapi$holdWeatherTimers(WorldProperties properties, int time) {
		return RetroGameRules.getBoolean(RetroGameRules.DO_WEATHER_CYCLE);
	}

	@WrapWithCondition(method = "updateWeatherCycles", at = {
		@At(value = "INVOKE", target = "Lnet/minecraft/world/WorldProperties;setRaining(Z)V"),
		@At(value = "INVOKE", target = "Lnet/minecraft/world/WorldProperties;setThundering(Z)V")})
	private boolean retroapi$holdWeather(WorldProperties properties, boolean on) {
		return RetroGameRules.getBoolean(RetroGameRules.DO_WEATHER_CYCLE);
	}

	/** Sleeping through the night clears the weather, which is the cycle's doing too. */
	@Inject(method = "clearWeather", at = @At("HEAD"), cancellable = true)
	private void retroapi$sleepKeepsWeather(CallbackInfo ci) {
		if (!RetroGameRules.getBoolean(RetroGameRules.DO_WEATHER_CYCLE)) {
			ci.cancel();
		}
	}
}
