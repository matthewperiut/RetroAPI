package com.periut.retrotweaks.mixin.client.sound;

import com.periut.retrotweaks.config.Config;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import paulscode.sound.SoundSystemConfig;

/**
 * "More Sound Channels" and "Merge Duplicate Sounds".
 *
 * <p>Beta creates its paulscode {@code SoundSystem} with the library default of 28 normal + 4 streaming
 * channels. When all 28 hold a playing sound, each new sound takes the channel of a playing one (round
 * robin, skipping priority sources), cutting it off mid-play; when all are priority sources (IC2 machine
 * loops play at volume 1.2, which paulscode treats as priority) new sounds get no channel at all. Measured
 * with 25 machine loops, rain, water and lava in range: 99% of sound starts cut a playing sound, median
 * 87 ms into it. Modern Minecraft asks OpenAL Soft for 247 + 8; paulscode stops creating channels at the
 * first source OpenAL refuses, so a device with fewer sources just gets fewer channels.</p>
 *
 * <p>Vanilla's 256 source names are raised to 1024 with the channels (see {@link #retrotweaks$moreSourceNames}).</p>
 *
 * <p>The same sound at the same block started twice in one tick (lava/water fizz runs once per neighbour
 * update) only doubles the volume and uses a second channel; the second start is skipped. Only a start that is
 * no louder than the one already playing is skipped: a block's dig hit and its break sound are the same name at
 * the same spot ("step.stone", hit at volume 0.25, break at 1.0), and on a tick that ends the dig both start
 * together, hit first. Skipping the louder one lost the break sound of a third of the blocks mined.</p>
 */
@Mixin(SoundManager.class)
public abstract class SoundManagerChannelsMixin {
	@Unique private static final int retrotweaks$NORMAL_CHANNELS = 247;
	@Unique private static final int retrotweaks$STREAMING_CHANNELS = 8;
	@Unique private static final int retrotweaks$SOURCE_NAMES = 1024;
	@Unique private static final long retrotweaks$DUPLICATE_WINDOW_NS = 50_000_000L;

	/** {id, x, y, z, nanoTime, volume} of the sounds started in the last 50 ms. */
	@Unique private final java.util.ArrayDeque<Object[]> retrotweaks$recent = new java.util.ArrayDeque<>();

	@Inject(method = "start", at = @At("HEAD"))
	private void retrotweaks$moreChannels(CallbackInfo ci) {
		if (Boolean.TRUE.equals(Config.SOUNDS.moreSoundChannels)) {
			SoundSystemConfig.setNumberNormalChannels(retrotweaks$NORMAL_CHANNELS);
			SoundSystemConfig.setNumberStreamingChannels(retrotweaks$STREAMING_CHANNELS);
		}
	}

	/**
	 * Vanilla names sources "sound_" + (counter % 256) and a new source takes over the channel of the old one
	 * with the same name. With 28 channels that never mattered; with 247, a long sound (liquid.water, ~10 s)
	 * was still playing when its name came round again at ~27 starts/s. 1024 names leave ~40 s.
	 */
	@ModifyConstant(method = {"playSound(Ljava/lang/String;FFFFF)V", "playSound(Ljava/lang/String;FF)V"}, constant = @Constant(intValue = 256))
	private int retrotweaks$moreSourceNames(int names) {
		return Boolean.TRUE.equals(Config.SOUNDS.moreSoundChannels) ? retrotweaks$SOURCE_NAMES : names;
	}

	@Inject(method = "playSound(Ljava/lang/String;FFFFF)V", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$mergeDuplicates(String id, float x, float y, float z, float volume, float pitch, CallbackInfo ci) {
		if (id == null || !Boolean.TRUE.equals(Config.SOUNDS.mergeDuplicateSounds)) {
			return;
		}
		long now = System.nanoTime();
		java.util.ArrayDeque<Object[]> recent = this.retrotweaks$recent;
		while (!recent.isEmpty() && now - (long) recent.peekFirst()[4] > retrotweaks$DUPLICATE_WINDOW_NS) {
			recent.pollFirst();
		}
		for (Object[] r : recent) {
			if (id.equals(r[0]) && Math.abs((float) r[1] - x) < 0.25F && Math.abs((float) r[2] - y) < 0.25F && Math.abs((float) r[3] - z) < 0.25F) {
				if (volume <= (float) r[5] * 1.01F) {
					if (com.periut.retrotweaks.feature.sound.SoundDiag.ENABLED) {
						com.periut.retrotweaks.feature.sound.SoundDiag.log("MERGED " + id + " " + x + " " + y + " " + z + " v=" + volume + " (playing v=" + r[5] + ")");
					}
					ci.cancel();
					return;
				}
				// Louder than the one playing (a break sound over the dig hit of the same tick): play it.
				r[5] = volume;
				return;
			}
		}
		if (recent.size() < 64) {
			recent.addLast(new Object[]{id, x, y, z, now, volume});
		}
	}
}
