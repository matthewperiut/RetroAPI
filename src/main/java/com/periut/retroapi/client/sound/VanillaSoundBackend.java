package com.periut.retroapi.client.sound;

import com.periut.retroapi.mixin.client.sound.SoundManagerAccessor;
import com.periut.retroapi.sound.api.RetroSoundCategory;
import com.periut.retroapi.sound.hook.SoundBackend;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.sound.Sound;
import net.minecraft.client.sound.SoundManager;
import paulscode.sound.SoundSystem;

/**
 * {@link SoundBackend} over the vanilla {@code SoundManager}'s paulscode {@code SoundSystem}. Start mirrors
 * vanilla {@code playSound(String,float,float,float,float,float)} (linear attenuation, range 16, or 16 x
 * volume above 1; none for {@link RetroSoundCategory#NO_FALLOFF}) but with our own source names so the source
 * can be looped, moved and stopped later.
 */
public final class VanillaSoundBackend implements SoundBackend {
	private static final float BASE_RANGE = 16.0F;
	private static final int ATTENUATION_NONE = 0;
	private static final int ATTENUATION_LINEAR = 2;

	private final SoundManager manager;

	public VanillaSoundBackend(SoundManager manager) {
		this.manager = manager;
	}

	private SoundManagerAccessor access() {
		return (SoundManagerAccessor) manager;
	}

	private static SoundSystem system() {
		return SoundManagerAccessor.retroapi$isStarted() ? SoundManagerAccessor.retroapi$getSoundSystem() : null;
	}

	@Override
	public float masterVolume() {
		GameOptions options = access().retroapi$getGameOptions();
		return options == null ? 0.0F : options.soundVolume;
	}

	@Override
	public boolean start(String name, String soundId, double x, double y, double z, float volume, float pitch, boolean loop) {
		SoundSystem system = system();
		if (system == null || masterVolume() == 0.0F || volume <= 0.0F) {
			return false;
		}
		Sound sound = access().retroapi$getSounds().get(soundId);
		if (sound == null) {
			return false;
		}
		system.newSource(volume > 1.0F, name, sound.soundFile, sound.id, loop, (float) x, (float) y, (float) z,
			RetroSoundCategory.NO_FALLOFF.contains(soundId) ? ATTENUATION_NONE : ATTENUATION_LINEAR, range(volume));
		system.setPitch(name, pitch);
		system.setVolume(name, Math.min(volume, 1.0F) * masterVolume());
		system.play(name);
		return true;
	}

	@Override
	public void stop(String name) {
		SoundSystem system = system();
		if (system != null) {
			// paulscode prints "Channel null in method 'stop'" for a source that already finished; removeSource still cleans up.
			if (system.playing(name)) {
				system.stop(name);
			}
			system.removeSource(name);
		}
	}

	@Override
	public void setVolume(String name, float volume) {
		SoundSystem system = system();
		if (system != null) {
			system.setVolume(name, Math.min(volume, 1.0F) * masterVolume());
			system.setDistOrRoll(name, range(volume));
		}
	}

	@Override
	public void setPitch(String name, float pitch) {
		SoundSystem system = system();
		if (system != null) {
			system.setPitch(name, pitch);
		}
	}

	@Override
	public void setPosition(String name, double x, double y, double z) {
		SoundSystem system = system();
		if (system != null) {
			system.setPosition(name, (float) x, (float) y, (float) z);
		}
	}

	@Override
	public boolean isPlaying(String name) {
		SoundSystem system = system();
		return system != null && system.playing(name);
	}

	private static float range(float volume) {
		return volume > 1.0F ? BASE_RANGE * volume : BASE_RANGE;
	}
}
