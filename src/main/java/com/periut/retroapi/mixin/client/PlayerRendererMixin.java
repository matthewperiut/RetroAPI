package com.periut.retroapi.mixin.client;

import com.periut.retroapi.RetroAPI;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
@Environment(EnvType.CLIENT)
public class PlayerRendererMixin {

	@Unique
	private int retroapi$helmetItemId = 0;

	@Unique
	private int retroapi$heldItemId = 0;

	@Inject(
		method = "renderMore(Lnet/minecraft/entity/player/PlayerEntity;F)V",
		at = @At("HEAD")
	)
	private void retroapi$captureItemIds(PlayerEntity player, float tickDelta, CallbackInfo ci) {
		// Armor slot 3 = head.
		retroapi$helmetItemId = player.inventory.armor[3] != null ? player.inventory.armor[3].getItem().id : 0;
		retroapi$heldItemId = player.inventory.getSelectedItem() != null ? player.inventory.getSelectedItem().itemId : 0;
	}

	@ModifyConstant(
		method = "renderMore(Lnet/minecraft/entity/player/PlayerEntity;F)V",
		constant = @Constant(intValue = 256, ordinal = 0)
	)
	private int retroapi$fixHelmetBlockCheck(int original) {
		return RetroAPI.isBlock(retroapi$helmetItemId) ? retroapi$helmetItemId + 1 : original;
	}

	@ModifyConstant(
		method = "renderMore(Lnet/minecraft/entity/player/PlayerEntity;F)V",
		constant = @Constant(intValue = 256, ordinal = 1)
	)
	private int retroapi$fixHeldBlockCheck(int original) {
		return RetroAPI.isBlock(retroapi$heldItemId) ? retroapi$heldItemId + 1 : original;
	}
}
