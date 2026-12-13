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

@Mixin(BoatItem.class)
public class BoatItemGhostMixin {
	@Unique private int retronetwork$countBefore;

	@Inject(method = "use", at = @At("HEAD"))
	private void retronetwork$countBefore(ItemStack stack, World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir) {
		this.retronetwork$countBefore = stack.count;
	}

	/** The stack only shrinks when vanilla's own raycast hit a block, which is where the server puts the boat. */
	@Inject(method = "use", at = @At("RETURN"))
	private void retronetwork$ghostBoat(ItemStack stack, World world, PlayerEntity user, CallbackInfoReturnable<ItemStack> cir,
			@Local HitResult hit) {
		if (!world.isRemote || hit == null || hit.type != HitResultType.BLOCK || stack.count >= this.retronetwork$countBefore) return;
		int y = hit.blockY;
		if (world.getBlockId(hit.blockX, y, hit.blockZ) == Block.SNOW.id) y--;
		GhostEntities.onPlaceVehicle(world, GhostEntities.BOAT, 0, hit.blockX + 0.5F, y + 1.0F, hit.blockZ + 0.5F);
	}
}
