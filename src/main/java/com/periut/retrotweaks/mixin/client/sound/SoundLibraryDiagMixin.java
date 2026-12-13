package com.periut.retrotweaks.mixin.client.sound;

import java.util.HashMap;
import java.util.List;

import com.periut.retrotweaks.feature.sound.SoundDiag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import paulscode.sound.Channel;
import paulscode.sound.Library;
import paulscode.sound.Source;

/** {@link SoundDiag} hooks in paulscode's channel allocator. Inert unless {@code -Dretrotweaks.soundLog=true}. */
@Mixin(value = Library.class, remap = false)
public abstract class SoundLibraryDiagMixin {
	@Shadow protected HashMap sourceMap;
	@Shadow protected List streamingChannels;
	@Shadow protected List normalChannels;
	@Shadow private String[] streamingChannelSourceNames;
	@Shadow private String[] normalChannelSourceNames;
	@Shadow private int nextStreamingChannel;
	@Shadow private int nextNormalChannel;

	@Inject(method = "getNextChannel", at = @At("HEAD"))
	private void retrotweaks$diagChannel(Source source, CallbackInfoReturnable<Channel> cir) {
		if (!SoundDiag.ENABLED || source == null || source.sourcename == null) {
			return;
		}
		boolean stream = source.toStream;
		String[] names = stream ? this.streamingChannelSourceNames : this.normalChannelSourceNames;
		List channels = stream ? this.streamingChannels : this.normalChannels;
		int n = Math.min(names.length, channels.size());
		for (int i = 0; i < n; i++) {
			if (source.sourcename.equals(names[i])) {
				return; // same name keeps its channel (see the REUSE line from newSource)
			}
		}
		int busy = SoundDiag.busy(names, channels, this.sourceMap);
		if (busy >= n) {
			int start = stream ? this.nextStreamingChannel : this.nextNormalChannel;
			Source victim = null;
			for (int k = 0; k < n; k++) {
				Object s = this.sourceMap.get(names[(start + k) % n]);
				if (s instanceof Source src && !src.priority) {
					victim = src;
					break;
				}
			}
			SoundDiag.log("STEAL " + (stream ? "stream" : "normal") + " busy=" + busy + "/" + n + " new=" + SoundDiag.describe(source)
				+ " victim=" + SoundDiag.describe(victim));
		}
	}

	@Inject(method = "getNextChannel", at = @At("RETURN"))
	private void retrotweaks$diagNoChannel(Source source, CallbackInfoReturnable<Channel> cir) {
		if (SoundDiag.ENABLED && source != null && cir.getReturnValue() == null) {
			SoundDiag.log("DROP " + SoundDiag.describe(source) + " (every channel holds a playing priority source)");
		}
	}

	@Inject(method = "play(Lpaulscode/sound/Source;)V", at = @At("HEAD"))
	private void retrotweaks$diagPlay(Source source, CallbackInfo ci) {
		if (!SoundDiag.ENABLED || source == null || source.rawDataStream || source.toStream) {
			return;
		}
		int busy = SoundDiag.busy(this.normalChannelSourceNames, this.normalChannels, this.sourceMap);
		String pos = source.position == null ? "" : String.format(" %.1f %.1f %.1f", source.position.x, source.position.y, source.position.z);
		SoundDiag.log("PLAY " + SoundDiag.describe(source) + pos + (source.toLoop ? " loop" : "") + (source.priority ? " prio" : "")
			+ " busy=" + busy + "/" + this.normalChannels.size());
	}
}
