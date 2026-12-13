package com.periut.retrotweaks.mixin.world.saving;

import com.periut.retroapi.storage.SidecarIo;
import com.periut.retroapi.storage.SidecarManager;
import com.periut.retrotweaks.RetroTweaks;
import com.periut.retrotweaks.feature.saving.BackgroundSaving;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.storage.AlphaWorldStorage;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
import java.util.List;

/**
 * "Background Saving" for level.dat: the NBT (world properties and, in singleplayer, the player) is built
 * here on the main thread, the gzip and the file swap happen on the save thread.
 *
 * <p>Taking over the method skips other injectors on it; the one RetroAPI has (snapshot the sidecars when
 * the level is saved) is done here instead. Off: vanilla runs untouched.
 */
@Mixin(AlphaWorldStorage.class)
public class AlphaWorldStorageSaveMixin {
	@Shadow @Final private File dir;

	@Inject(method = "save(Lnet/minecraft/world/WorldProperties;Ljava/util/List;)V", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$saveInBackground(WorldProperties properties, List<?> players, CallbackInfo ci) {
		if (!BackgroundSaving.enabled()) {
			return;
		}
		byte[] raw;
		try {
			@SuppressWarnings("unchecked")
			NbtCompound data = properties.asNbt((List) players);
			NbtCompound root = new NbtCompound();
			root.put("Data", data);
			raw = SidecarIo.snapshot(root);
		} catch (Exception e) {
			RetroTweaks.LOGGER.error("Could not build level.dat for {}; saving it the vanilla way", this.dir, e);
			return;
		}
		SidecarManager.saveAll();
		BackgroundSaving.queueLevelDat(this.dir, raw);
		ci.cancel();
	}
}
