package com.periut.retrotweaks.mixin.client;

import com.periut.retrotweaks.feature.saving.BackgroundSaving;

import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * "Background Saving": the pause menu saves a few chunks a frame through {@code attemptSaving}. A paused
 * world does not tick, so when that save finishes, snapshot the sidecars here and let the held chunk
 * writes go to disk (without waiting for them).
 */
@Mixin(World.class)
public class PauseSaveCommitMixin {
	@Inject(method = "attemptSaving", at = @At("RETURN"))
	private void retrotweaks$commitWhenDone(int step, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && BackgroundSaving.queued() > 0 && !((World) (Object) this).isRemote) {
			com.periut.retroapi.storage.SidecarManager.saveAll();
		}
	}
}
