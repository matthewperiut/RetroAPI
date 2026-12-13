package com.periut.retronetwork.predict.mixin.client;

import com.periut.retroapi.minecart.RetroMinecartItem;
import com.periut.retronetwork.predict.RetroPrediction;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** RetroAPI minecarts (Railcraft's TNT and work carts) placed on a rail: the vanilla minecart ghost, by class. */
@Mixin(RetroMinecartItem.class)
public class RetroMinecartItemGhostMixin {
	@Inject(method = "useOnBlock", at = @At("RETURN"))
	private void retronetwork$ghostCart(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side,
			CallbackInfoReturnable<Boolean> cir) {
		if (world.isRemote && cir.getReturnValueZ()) {
			RetroPrediction.ghost(((RetroMinecartItem) (Object) this).getCartType().create(world, x + 0.5F, y + 0.5F, z + 0.5F), 0.0);
		}
	}
}
