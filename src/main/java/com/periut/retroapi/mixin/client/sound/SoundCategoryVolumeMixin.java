package com.periut.retroapi.mixin.client.sound;

import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retroapi.sound.api.RetroSoundCategory;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Scales vanilla positional sounds ({@code world.playSound} ends here, e.g. cave ambience) by their
 * {@link RetroSoundCategory} volume. Vanilla already plays nothing at volume 0.
 */
@Mixin(SoundManager.class)
public abstract class SoundCategoryVolumeMixin {
	@ModifyVariable(method = "playSound(Ljava/lang/String;FFFFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 3)
	private float retroapi$categoryVolume(float volume, @Local(argsOnly = true) String id) {
		return volume * RetroSoundCategory.volumeFor(id);
	}
}
