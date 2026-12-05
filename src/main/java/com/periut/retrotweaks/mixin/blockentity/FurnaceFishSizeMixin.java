package com.periut.retrotweaks.mixin.blockentity;

import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.fishing.Fishing;

import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cooking a raw fish keeps the size it was caught at, instead of coming out of the furnace as a
 * plain COOKED_FISH with the size reset to zero. From FishinFoodTweaks.
 *
 * <p>craftRecipe() builds the cooked stack fresh, so the raw fish's damage (its size) is captured
 * at its head and re-applied once tick() returns. The species is remembered too, so one of the
 * four non-vanilla fish (see {@link Fishing}) cooks into its own cooked item;
 * {@link Fishing#rawFishType} is -1 for the vanilla fish, giving plain COOKED_FISH.
 *
 * <p>State is per-instance on purpose: a static would let two furnaces finishing in the same tick
 * swap sizes.
 */
@Mixin(FurnaceBlockEntity.class)
public abstract class FurnaceFishSizeMixin {

	@Shadow
	private ItemStack[] inventory;

	@Unique
	private boolean retrotweaks$rawFishConsumed;

	@Unique
	private int retrotweaks$cookedFishSize;

	/** -1 for vanilla RAW_FISH, otherwise an index into {@link Fishing#COOKED}. */
	@Unique
	private int retrotweaks$cookedFishType = -1;

	@Inject(method = "craftRecipe", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$captureFishSize(CallbackInfo ci) {
		if (Config.FISHING.randomFishSizes) {
			ItemStack input = this.inventory[0];
			if (input != null && Fishing.isRawFish(input)) {
				retrotweaks$cookedFishSize = input.getDamage();
				retrotweaks$cookedFishType = Fishing.rawFishType(input.itemId);
				retrotweaks$rawFishConsumed = true;
			}
		}
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void retrotweaks$applyFishSize(CallbackInfo ci) {
		if (retrotweaks$rawFishConsumed) {
			this.inventory[2] = retrotweaks$cookedFishType < 0
				? new ItemStack(Item.COOKED_FISH)
				: new ItemStack(Fishing.COOKED[retrotweaks$cookedFishType]);
			this.inventory[2].setDamage(retrotweaks$cookedFishSize);
			retrotweaks$rawFishConsumed = false;
			retrotweaks$cookedFishType = -1;
		}
	}
}
