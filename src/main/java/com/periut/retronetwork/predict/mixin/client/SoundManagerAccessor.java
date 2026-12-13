package com.periut.retronetwork.predict.mixin.client;

import net.minecraft.client.sound.SoundManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import paulscode.sound.SoundSystem;

@Mixin(SoundManager.class)
public interface SoundManagerAccessor {

	@Accessor("soundSourceSuffix")
	int retronetwork$getSourceSuffix();

	@Accessor("soundSystem")
	static SoundSystem retronetwork$getSoundSystem() {
		throw new AssertionError();
	}
}
