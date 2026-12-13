package net.minecraft.recipe;

import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;

public interface CraftingRecipe {
	boolean matches(CraftingInventory craftingInventory);

	ItemStack craft(CraftingInventory craftingInventory);

	int getSize();

	ItemStack getOutput();
}
