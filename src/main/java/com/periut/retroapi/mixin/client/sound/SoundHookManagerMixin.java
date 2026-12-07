package com.periut.retroapi.mixin.client.sound;

import com.periut.retroapi.client.sound.VanillaSoundBackend;
import com.periut.retroapi.sound.hook.SoundHooks;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Installs {@link VanillaSoundBackend} for {@link SoundHooks} at TAIL of {@code loadSounds} (the same hook
 * point StationAPI's audio loader uses; both only append, so order does not matter), and drops handle
 * bookkeeping at HEAD of {@code stop()} (engine cleanup at shutdown). No {@code @Implements} any more, so
 * the injectors carry the usual {@code retroapi$} prefix safely.
 */
@Mixin(SoundManager.class)
public abstract class SoundHookManagerMixin {
	@Inject(method = "loadSounds", at = @At("TAIL"))
	private void retroapi$installSoundBackend(GameOptions options, CallbackInfo ci) {
		SoundHooks.setBackend(new VanillaSoundBackend((SoundManager) (Object) this));
	}

	@Inject(method = "stop", at = @At("HEAD"))
	private void retroapi$dropSoundHooks(CallbackInfo ci) {
		SoundHooks.dropAll();
	}
}
