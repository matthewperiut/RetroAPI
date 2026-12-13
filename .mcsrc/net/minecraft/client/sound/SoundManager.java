package net.minecraft.client.sound;

import java.io.File;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.GameOptions;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import paulscode.sound.SoundSystem;
import paulscode.sound.SoundSystemConfig;
import paulscode.sound.codecs.CodecJOrbis;
import paulscode.sound.codecs.CodecMus;
import paulscode.sound.codecs.CodecWav;
import paulscode.sound.libraries.LibraryLWJGLOpenAL;

@Environment(EnvType.CLIENT)
public class SoundManager {
	private static SoundSystem soundSystem;
	private SoundEntry sounds = new SoundEntry();
	private SoundEntry streamingSounds = new SoundEntry();
	private SoundEntry music = new SoundEntry();
	private int soundSourceSuffix = 0;
	private GameOptions gameOptions;
	private static boolean started = false;
	private Random random = new Random();
	private int timeUntilNextSong = this.random.nextInt(12000);

	public void loadSounds(GameOptions gameOptions) {
		this.streamingSounds.isRandom = false;
		this.gameOptions = gameOptions;
		if (!started && (gameOptions == null || gameOptions.soundVolume != 0.0F || gameOptions.musicVolume != 0.0F)) {
			this.start();
		}
	}

	private void start() {
		try {
			float f = this.gameOptions.soundVolume;
			float g = this.gameOptions.musicVolume;
			this.gameOptions.soundVolume = 0.0F;
			this.gameOptions.musicVolume = 0.0F;
			this.gameOptions.save();
			SoundSystemConfig.addLibrary(LibraryLWJGLOpenAL.class);
			SoundSystemConfig.setCodec("ogg", CodecJOrbis.class);
			SoundSystemConfig.setCodec("mus", CodecMus.class);
			SoundSystemConfig.setCodec("wav", CodecWav.class);
			soundSystem = new SoundSystem();
			this.gameOptions.soundVolume = f;
			this.gameOptions.musicVolume = g;
			this.gameOptions.save();
		} catch (Throwable throwable) {
			throwable.printStackTrace();
			System.err.println("error linking with the LibraryJavaSound plug-in");
		}

		started = true;
	}

	public void updateMusicVolume() {
		if (!started && (this.gameOptions.soundVolume != 0.0F || this.gameOptions.musicVolume != 0.0F)) {
			this.start();
		}

		if (started) {
			if (this.gameOptions.musicVolume == 0.0F) {
				soundSystem.stop("BgMusic");
			} else {
				soundSystem.setVolume("BgMusic", this.gameOptions.musicVolume);
			}
		}
	}

	public void stop() {
		if (started) {
			soundSystem.cleanup();
		}
	}

	public void loadSound(String id, File soundFile) {
		this.sounds.loadStatic(id, soundFile);
	}

	public void loadStreaming(String id, File soundFile) {
		this.streamingSounds.loadStatic(id, soundFile);
	}

	public void loadMusic(String id, File soundFile) {
		this.music.loadStatic(id, soundFile);
	}

	public void tick() {
		if (started && this.gameOptions.musicVolume != 0.0F) {
			if (!soundSystem.playing("BgMusic") && !soundSystem.playing("streaming")) {
				if (this.timeUntilNextSong > 0) {
					this.timeUntilNextSong--;
					return;
				}

				Sound sound = this.music.getSounds();
				if (sound != null) {
					this.timeUntilNextSong = this.random.nextInt(12000) + 12000;
					soundSystem.backgroundMusic("BgMusic", sound.soundFile, sound.id, false);
					soundSystem.setVolume("BgMusic", this.gameOptions.musicVolume);
					soundSystem.play("BgMusic");
				}
			}
		}
	}

	public void updateListenerPosition(LivingEntity player, float scale) {
		if (started && this.gameOptions.soundVolume != 0.0F) {
			if (player != null) {
				float f3 = player.prevYaw + (player.yaw - player.prevYaw) * scale;
				double d = player.prevX + (player.x - player.prevX) * scale;
				double e = player.prevY + (player.y - player.prevY) * scale;
				double f6 = player.prevZ + (player.z - player.prevZ) * scale;
				float g = MathHelper.cos(-f3 * (float) (Math.PI / 180.0) - (float) Math.PI);
				float h = MathHelper.sin(-f3 * (float) (Math.PI / 180.0) - (float) Math.PI);
				float i = -h;
				float j = 0.0F;
				float k = -g;
				float l = 0.0F;
				float m = 1.0F;
				float n = 0.0F;
				soundSystem.setListenerPosition((float)d, (float)e, (float)f6);
				soundSystem.setListenerOrientation(i, j, k, l, m, n);
			}
		}
	}

	public void playStreaming(String id, float x, float y, float z, float volume, float pitch) {
		if (started && this.gameOptions.soundVolume != 0.0F) {
			String string = "streaming";
			if (soundSystem.playing("streaming")) {
				soundSystem.stop("streaming");
			}

			if (id != null) {
				Sound sound = this.streamingSounds.get(id);
				if (sound != null && volume > 0.0F) {
					if (soundSystem.playing("BgMusic")) {
						soundSystem.stop("BgMusic");
					}

					float f = 16.0F;
					soundSystem.newStreamingSource(true, string, sound.soundFile, sound.id, false, x, y, z, 2, f * 4.0F);
					soundSystem.setVolume(string, 0.5F * this.gameOptions.soundVolume);
					soundSystem.play(string);
				}
			}
		}
	}

	public void playSound(String id, float x, float y, float z, float volume, float pitch) {
		if (started && this.gameOptions.soundVolume != 0.0F) {
			Sound sound = this.sounds.get(id);
			if (sound != null && volume > 0.0F) {
				this.soundSourceSuffix = (this.soundSourceSuffix + 1) % 256;
				String string = "sound_" + this.soundSourceSuffix;
				float f = 16.0F;
				if (volume > 1.0F) {
					f *= volume;
				}

				soundSystem.newSource(volume > 1.0F, string, sound.soundFile, sound.id, false, x, y, z, 2, f);
				soundSystem.setPitch(string, pitch);
				if (volume > 1.0F) {
					volume = 1.0F;
				}

				soundSystem.setVolume(string, volume * this.gameOptions.soundVolume);
				soundSystem.play(string);
			}
		}
	}

	public void playSound(String id, float volume, float pitch) {
		if (started && this.gameOptions.soundVolume != 0.0F) {
			Sound sound = this.sounds.get(id);
			if (sound != null) {
				this.soundSourceSuffix = (this.soundSourceSuffix + 1) % 256;
				String string = "sound_" + this.soundSourceSuffix;
				soundSystem.newSource(false, string, sound.soundFile, sound.id, false, 0.0F, 0.0F, 0.0F, 0, 0.0F);
				if (volume > 1.0F) {
					volume = 1.0F;
				}

				volume *= 0.25F;
				soundSystem.setPitch(string, pitch);
				soundSystem.setVolume(string, volume * this.gameOptions.soundVolume);
				soundSystem.play(string);
			}
		}
	}
}
