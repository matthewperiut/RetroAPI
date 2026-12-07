package com.periut.retroapi.stationapi.mixin;

import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Creative breaks a NyaLib multipart component (a microblock cover, panel, slab...) in one hit, like any
 * block - and only that component, because the instant answer goes through NyaLib's own per-part break
 * path: its interaction manager breaks the hit component as soon as {@code getHardness(player)} (its
 * breaking delta) reaches 1, and removes just that part from the multipart state.
 *
 * <p>Multipart components are not blocks, so neither {@code CreativeBreakingDeltaMixin} nor the native
 * {@code Block.getHardness} hook ever sees them. {@code @Pseudo}: NyaLib is optional; without it this mixin
 * is skipped.
 */
@Pseudo
@Mixin(targets = "net.danygames2014.nyalib.multipart.MultipartComponent")
public class NyaLibMultipartCreativeBreakMixin {

	@Inject(method = "getHardness", at = @At("HEAD"), cancellable = true, remap = false)
	private void retroapi$creativeBreaksInstantly(PlayerEntity player, CallbackInfoReturnable<Float> cir) {
		if (player != null && RetroGameModes.get(player) == RetroGameMode.CREATIVE) {
			cir.setReturnValue(1.0F);
		}
	}
}
