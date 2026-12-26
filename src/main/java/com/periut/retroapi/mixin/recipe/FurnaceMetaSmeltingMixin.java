package com.periut.retroapi.mixin.recipe;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.register.recipe.RetroRecipes;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.SmeltingRecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Metadata-specific smelting ({@link RetroRecipes#addSmelting(int, int, ItemStack)}) in the vanilla furnace:
 * vanilla looks its result up by the input's id alone. Off under StationAPI (RetroAPIMixinPlugin), which
 * redirects these calls to its own stack-aware smelting, where RetroAPI hands such recipes instead.
 *
 * <p>Also recipes that give more than one item: vanilla only gives them all when the output slot is empty.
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

	/** As 1.2.5: no smelting until everything the recipe gives fits on the output stack. */
	@ModifyReturnValue(method = "canAcceptRecipeOutput", at = @At("RETURN"))
	private boolean retroapi$fitsWholeResult(boolean accepts) {
		ItemStack output = this.inventory[2];
		if (!accepts || output == null) return accepts;
		ItemStack result = RetroRecipes.getSmeltingResult(this.inventory[0]);
		return result == null
			|| output.count + result.count <= Math.min(((Inventory) (Object) this).getMaxCountPerStack(), result.getMaxCount());
	}

	/** Vanilla's {@code inventory[2].count++}: add what the recipe gives, not always one. */
	@ModifyExpressionValue(method = "craftRecipe", at = @At(value = "CONSTANT", args = "intValue=1", ordinal = 0))
	private int retroapi$addWholeResult(int one) {
		ItemStack result = RetroRecipes.getSmeltingResult(this.inventory[0]);
		return result == null ? one : result.count;
	}
}
