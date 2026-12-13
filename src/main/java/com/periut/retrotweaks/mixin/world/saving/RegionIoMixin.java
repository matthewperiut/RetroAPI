package com.periut.retrotweaks.mixin.world.saving;

import com.periut.retrotweaks.feature.saving.BackgroundSaving;

import net.minecraft.world.chunk.storage.RegionIo;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * "Background Saving": closing the region files (server stop, world switch, the 256-open-files cap) first
 * waits for every queued write. The I/O thread never takes RegionIo's lock, so this cannot deadlock.
 */
@Mixin(RegionIo.class)
public class RegionIoMixin {

	@Inject(method = "flush", at = @At("HEAD"))
	private static void retrotweaks$drainBeforeClose(CallbackInfo ci) {
		if (BackgroundSaving.queued() > 0) {
			// Held writes name RegionFile objects this is about to close.
			BackgroundSaving.flushAll();
		}
	}
}
