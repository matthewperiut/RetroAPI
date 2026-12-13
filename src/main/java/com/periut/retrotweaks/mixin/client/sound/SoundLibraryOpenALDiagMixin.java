package com.periut.retrotweaks.mixin.client.sound;

import com.periut.retrotweaks.feature.sound.SoundDiag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import paulscode.sound.FilenameURL;
import paulscode.sound.Library;
import paulscode.sound.Source;
import paulscode.sound.libraries.LibraryLWJGLOpenAL;

/** {@link SoundDiag}: a new source replacing a still-playing one of the same name. Inert unless enabled. */
@Mixin(value = LibraryLWJGLOpenAL.class, remap = false)
public abstract class SoundLibraryOpenALDiagMixin {
	@Inject(method = "newSource", at = @At("HEAD"))
	private void retrotweaks$diagReuse(boolean priority, boolean toStream, boolean toLoop, String name, FilenameURL file,
		float x, float y, float z, int att, float dist, CallbackInfo ci) {
		if (!SoundDiag.ENABLED) {
			return;
		}
		Object old = ((Library) (Object) this).getSources().get(name);
		if (old instanceof Source src && src.playing()) {
			SoundDiag.log("REUSE " + SoundDiag.describe(src) + " by " + (file == null ? "?" : file.getFilename()));
		}
	}
}
