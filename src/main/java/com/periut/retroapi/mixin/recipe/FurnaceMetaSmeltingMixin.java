package com.periut.retroapi.mixin.recipe;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.register.recipe.RetroRecipes;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.SmeltingRecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Metadata-specific smelting ({@link RetroRecipes#addSmelting(int, int, ItemStack)}) in the vanilla furnace:
 * vanilla looks its result up by the input's id alone. Off under StationAPI (RetroAPIMixinPlugin), which
 * redirects these calls to its own stack-aware smelting, where RetroAPI hands such recipes instead.
 */
@Mixin(FurnaceBlockEntity.class)
public class FurnaceMetaSmeltingMixin {
	@Shadow
	private ItemStack[] inventory;

	@WrapOperation(method = {"canAcceptRecipeOutput", "craftRecipe"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/recipe/SmeltingRecipeManager;craft(I)Lnet/minecraft/item/ItemStack;"))
	private ItemStack retroapi$metaSmelting(SmeltingRecipeManager manager, int inputId, Operation<ItemStack> original) {
		ItemStack input = this.inventory[0];
		ItemStack meta = input == null ? null : RetroRecipes.getMetaSmeltingResult(inputId, input.getDamage());
		return meta != null ? meta : original.call(manager, inputId);
	}
}
