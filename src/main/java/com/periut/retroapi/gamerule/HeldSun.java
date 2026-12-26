package com.periut.retroapi.gamerule;

import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;

/**
 * How far the sun lags the world clock, in ticks: what {@code doDaylightCycle=false} has held back so far. Zero again
 * once the rule is back on: the clock then jumps forward to the time of day the sky shows.
 * Implemented on {@link WorldProperties} by mixin, so it is saved and follows the player between dimensions
 * the way the clock does.
 *
 * <p>The clock itself ({@code World.getTime()}) must never stop: beta runs scheduled block ticks when it passes
 * them, so a stopped clock leaves sand and gravel hanging and freezes liquids, repeaters and autosave.
 */
public interface HeldSun {
	long retroapi$heldSun();

	void retroapi$holdSun(long ticks);

	/** The time the sky shows. Equal to {@code world.getTime()} while the daylight cycle is on. */
	static long dayTime(World world) {
		return dayTime(world.getProperties());
	}

	static long dayTime(WorldProperties properties) {
		return properties.getTime() - ((HeldSun) properties).retroapi$heldSun();
	}
}
