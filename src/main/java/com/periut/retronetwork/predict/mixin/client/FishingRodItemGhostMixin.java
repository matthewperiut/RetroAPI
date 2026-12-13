package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.GhostEntities;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FishingRodItem.class)
public class FishingRodItemGhostMixin {
	/** The cast branch (no bobber out), where the server spawns its bobber. */
	@Inject(method = "use", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;playSound(Lnet/minecraft/entity/Entity;Ljava/lang/String;FF)V"))
	private void retronetwork$ghostBobber(ItemStack stack, World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
		if (world.isRemote) GhostEntities.onCast(world, user);
	}
}
