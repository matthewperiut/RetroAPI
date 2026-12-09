package com.periut.retroapi.mixin.client;

import com.periut.retroapi.RetroAPI;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
@Environment(EnvType.CLIENT)
public class PlayerRendererMixin {

	@Shadow
	private BipedEntityModel bipedModel;

	@Shadow
	private BipedEntityModel armor1;

	@Shadow
	private BipedEntityModel armor2;

	/**
	 * The renderer (and its three models) is shared by every player. Vanilla sets {@code riding} on the
	 * base model and only the armor model bound last, so the flag of whichever player was drawn before
	 * leaks into the next one: armor layers of a walking player kept the riding pose. Set all three
	 * from the player actually being drawn.
	 */
	@Inject(method = "render(Lnet/minecraft/entity/player/PlayerEntity;DDDFF)V", at = @At("HEAD"))
	private void retroapi$syncRidingPose(PlayerEntity player, double x, double y, double z, float yaw, float tickDelta, CallbackInfo ci) {
		boolean riding = player.hasVehicle();
		this.bipedModel.riding = riding;
		this.armor1.riding = riding;
		this.armor2.riding = riding;
	}

	/**
	 * The first-person hand calls setAngles on the shared model without setting {@code riding}, so once any
	 * riding player had been drawn (another player in a boat or minecart on a server, or yourself in third
	 * person) every client's first-person arm was drawn tilted by the riding pose. The hand is never riding.
	 */
	@Inject(method = "renderHand", at = @At("HEAD"))
	private void retroapi$handNotRiding(CallbackInfo ci) {
		this.bipedModel.riding = false;
	}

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
