package com.periut.retrotweaks.mixin.server;

import com.periut.retroapi.storage.SidecarIo;
import com.periut.retrotweaks.RetroTweaks;
import com.periut.retrotweaks.feature.saving.BackgroundSaving;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.storage.AlphaWorldStorage;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;

/**
 * "Background Saving" for player files (dedicated server): {@code player.write} runs here, the gzip and
 * the atomic file replace on the save thread. A player who logs back in before the write lands is loaded
 * from the queued copy.
 */
@Mixin(AlphaWorldStorage.class)
public class AlphaWorldStoragePlayerSaveMixin {
	@Shadow @Final private File playerDataDir;

	@Inject(method = "savePlayerData", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$savePlayerInBackground(PlayerEntity player, CallbackInfo ci) {
		if (!BackgroundSaving.enabled()) {
			return;
		}
		try {
			NbtCompound nbt = new NbtCompound();
			player.write(nbt);
			BackgroundSaving.queuePlayer(new File(this.playerDataDir, player.name + ".dat"), SidecarIo.snapshot(nbt));
			ci.cancel();
		} catch (Exception e) {
			RetroTweaks.LOGGER.warn("Could not queue player data for {}; saving it the vanilla way", player.name, e);
		}
	}

	@Inject(method = "loadPlayerData(Ljava/lang/String;)Lnet/minecraft/nbt/NbtCompound;", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$loadQueuedPlayer(String name, CallbackInfoReturnable<NbtCompound> cir) {
		byte[] raw = BackgroundSaving.pendingPlayer(new File(this.playerDataDir, name + ".dat"));
		if (raw != null) {
			try {
				cir.setReturnValue(NbtIo.read(new DataInputStream(new ByteArrayInputStream(raw))));
			} catch (Exception e) {
				RetroTweaks.LOGGER.warn("Could not read queued player data for {}", name, e);
			}
		}
	}
}
