package com.periut.retrotweaks.mixin.recipe;

import com.periut.retroapi.component.RetroComponentHolder;
import com.periut.retroapi.energy.EnergyItem;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.recipe.RecipeTweaks;

import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipeManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CraftingRecipeManager.class)
public class CraftingRecipeManagerMixin {

	@Inject(method = "<init>", at = @At("TAIL"))
	private void retrotweaks$applyRecipeTweaks(CallbackInfo ci) {
		RecipeTweaks.install((CraftingRecipeManager) (Object) this);
	}

	/**
	 * Combining two damaged tools, weapons or armor pieces of the same kind repairs them, as in modern
	 * Minecraft.
	 *
	 * <p>Runs before the recipe list is consulted because it is not a recipe: it matches any pair of
	 * damaged items of one type. From UniTweaks by way of AnnoyanceFix.
	 *
	 * <p>The pair must be alone in the grid, as in 1.2.5: real recipes also take two or more of a
	 * damageable item (four batteries, two diamond picks), and those must reach the recipe list.
	 *
	 * <p>Armor and weapons/tools have separate config switches; {@code ArmorItem} means armor,
	 * anything else damageable a weapon or tool.
	 */
	@Inject(method = "craft", at = @At("HEAD"), cancellable = true)
	private void retrotweaks$repairInCraftingGrid(CraftingInventory inventory, CallbackInfoReturnable<ItemStack> cir) {
		if (!Config.RECIPES.enableRecipes) return;

		ItemStack first = null;
		ItemStack second = null;
		for (int slot = 0; slot < inventory.size(); slot++) {
			ItemStack stack = inventory.getStack(slot);
			if (stack == null) continue;
			if (first == null) {
				first = stack;
			} else if (second == null) {
				second = stack;
			} else {
				return; // a third item: some recipe's grid
			}
		}
		if (second == null || first.getItem() != second.getItem() || !first.getItem().isDamageable()) return;

		Item item = first.getItem();
		// The result is a new stack: charge, names and other data of the two would be gone.
		if (item instanceof EnergyItem || retrotweaks$holdsData(first) || retrotweaks$holdsData(second)) return;
		boolean armor = item instanceof ArmorItem;
		if (!(armor ? Config.RECIPES.armorRepair : Config.RECIPES.toolRepair)) return;
		int remainingA = item.getMaxDamage() - first.getDamage();
		int remainingB = item.getMaxDamage() - second.getDamage();
		// The 10% bonus matches modern Minecraft's repair bonus.
		int repaired = remainingA + remainingB + item.getMaxDamage() * 10 / 100;
		cir.setReturnValue(new ItemStack(item, 1, Math.max(0, item.getMaxDamage() - repaired)));
	}

	@Unique
	private static boolean retrotweaks$holdsData(ItemStack stack) {
		return !((RetroComponentHolder) (Object) stack).retroapi$components().isEmpty();
	}
}
