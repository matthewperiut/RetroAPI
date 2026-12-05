package com.periut.retroapi.mixin.client.sound;

import com.periut.retroapi.sound.api.CustomSoundMap;
import com.periut.retroapi.sound.impl.SoundAutoLoader;
import com.periut.retroapi.sound.impl.SoundChannelAccess;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.sound.SoundEntry;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs the {@link SoundAutoLoader} at the TAIL of {@code SoundManager.loadSounds(GameOptions)}, the
 * per-startup init after which the three per-channel {@code SoundEntry} holders exist: {@code sounds}
 * ("sound" channel, {@code isRandom=true}), {@code streamingSounds} ("streaming" channel) and
 * {@code music}. Same hook point as StationAPI's {@code SoundManagerMixin}.
 *
 * <p>Disabled by {@code RetroAPIMixinPlugin} when StationAPI is present (its
 * {@code station-audio-loader-v0} owns this).</p>
 */
@Mixin(SoundManager.class)
public abstract class SoundEngineMixin {
	@Shadow
	private SoundEntry sounds;

	@Shadow
	private SoundEntry streamingSounds;

	@Shadow
	private SoundEntry music;

	@Inject(method = "loadSounds", at = @At("TAIL"))
	private void retroapi$autoloadSounds(GameOptions options, CallbackInfo ci) {
		CustomSoundMap soundCh = (CustomSoundMap) (Object) this.sounds;
		CustomSoundMap streamingCh = (CustomSoundMap) (Object) this.streamingSounds;
		CustomSoundMap musicCh = (CustomSoundMap) (Object) this.music;
		SoundChannelAccess.set(soundCh, streamingCh, musicCh);
		SoundAutoLoader.loadAll(soundCh, streamingCh, musicCh);
	}
}
