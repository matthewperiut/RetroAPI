package com.periut.retronetwork.predict.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retronetwork.predict.client.GhostEntities;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BoatItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MinecartItem;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResultType;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecartItem.class)
public class MinecartItemGhostMixin {
	@Shadow public int type;

	@Inject(method = "useOnBlock", at = @At("RETURN"))
	private void retronetwork$ghostMinecart(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side,
			CallbackInfoReturnable<Boolean> cir) {
		if (world.isRemote && cir.getReturnValueZ()) {
			GhostEntities.onPlaceVehicle(world, GhostEntities.MINECART, this.type, x + 0.5F, y + 0.5F, z + 0.5F);
		}
	}
}
