package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.GhostEntities;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.EggItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SnowballItem;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SnowballItem.class)
public class SnowballItemGhostMixin {
	@Inject(method = "use", at = @At("TAIL"))
	private void retronetwork$ghostSnowball(ItemStack stack, World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
		if (world.isRemote) GhostEntities.onThrow(world, user, GhostEntities.SNOWBALL);
	}
}
