package com.periut.retrotweaks.mixin.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.Timer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The frame timer's clock: where {@code advance} measures the time since the last frame from. */
@Environment(EnvType.CLIENT)
@Mixin(Timer.class)
public interface TimerAccessor {

	@Accessor("timeSec")
	void retrotweaks$setTimeSec(double seconds);

	@Accessor("prevTickTime")
	void retrotweaks$setPrevTickTime(long millis);
}
