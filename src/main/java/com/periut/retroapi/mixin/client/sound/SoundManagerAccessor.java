package com.periut.retroapi.mixin.client.sound;

import net.minecraft.client.option.GameOptions;
import net.minecraft.client.sound.SoundEntry;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import paulscode.sound.SoundSystem;

/**
 * Read access to the vanilla {@code SoundManager} internals {@code VanillaSoundBackend} needs. An accessor
 * rather than {@code @Implements} on the manager: soft-implements treats every {@code retroapi$} method in
 * the mixin as an interface method (the 0b8aa55 launch crash), and adds nothing StationAPI could collide with.
 */
@Mixin(SoundManager.class)
public interface SoundManagerAccessor {
	@Accessor("soundSystem")
	static SoundSystem retroapi$getSoundSystem() {
		throw new AssertionError();
	}

	@Accessor("started")
	static boolean retroapi$isStarted() {
		throw new AssertionError();
	}

	@Accessor("sounds")
	SoundEntry retroapi$getSounds();

	@Accessor("gameOptions")
	GameOptions retroapi$getGameOptions();
}
