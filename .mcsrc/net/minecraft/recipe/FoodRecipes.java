package net.minecraft.recipe;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class FoodRecipes {
	public void add(CraftingRecipeManager recipeManager) {
		recipeManager.addShapedRecipe(new ItemStack(Item.MUSHROOM_STEW), "Y", "X", "#", 'X', Block.BROWN_MUSHROOM, 'Y', Block.RED_MUSHROOM, '#', Item.BOWL);
		recipeManager.addShapedRecipe(new ItemStack(Item.MUSHROOM_STEW), "Y", "X", "#", 'X', Block.RED_MUSHROOM, 'Y', Block.BROWN_MUSHROOM, '#', Item.BOWL);
		recipeManager.addShapedRecipe(new ItemStack(Item.COOKIE, 8), "#X#", 'X', new ItemStack(Item.DYE, 1, 3), '#', Item.WHEAT);
	}
}
