package com.periut.retronetwork.warm;

import com.periut.retroapi.mixin.recipe.FurnaceFuelAccessor;
import com.periut.retronetwork.warm.mixin.FurnaceModelInvoker;

import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.item.ItemStack;

/**
 * The vanilla furnace's tick, without the world: the same order as {@code FurnaceBlockEntity.tick}'s server
 * branch, through the furnace's own (mixin-extended) fuel table and recipe checks, minus the lit-block update.
 */
public final class FurnaceModel {

	private FurnaceModel() {}

	public static void tick(FurnaceBlockEntity f, boolean complete) {
		FurnaceModelInvoker inv = (FurnaceModelInvoker) f;
		if (f.burnTime > 0) f.burnTime--;
		if (f.burnTime == 0 && inv.retronetwork$canSmelt()) {
			ItemStack fuel = f.getStack(1);
			f.fuelTime = f.burnTime = ((FurnaceFuelAccessor) f).retroapi$getFuelTime(fuel);
			// An open screen's fuel is the server's to take: if its input ran out first it never burns this piece,
			// and it would not resend a stack it never changed.
			if (complete && f.burnTime > 0 && fuel != null) {
				fuel.count--;
				if (fuel.count == 0) f.setStack(1, null);
			}
		}
		if (f.burnTime > 0 && inv.retronetwork$canSmelt()) {
			if (f.cookTime < 199 || complete) f.cookTime++;
			if (f.cookTime >= 200) {
				f.cookTime = 0;
				f.craftRecipe();
			}
		} else {
			f.cookTime = 0;
		}
	}
}
