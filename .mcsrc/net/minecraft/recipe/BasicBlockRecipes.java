package net.minecraft.recipe;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

public class BasicBlockRecipes {
	public void add(CraftingRecipeManager recipeManager) {
		recipeManager.addShapedRecipe(new ItemStack(Block.CHEST), "###", "# #", "###", '#', Block.PLANKS);
		recipeManager.addShapedRecipe(new ItemStack(Block.FURNACE), "###", "# #", "###", '#', Block.COBBLESTONE);
		recipeManager.addShapedRecipe(new ItemStack(Block.CRAFTING_TABLE), "##", "##", '#', Block.PLANKS);
		recipeManager.addShapedRecipe(new ItemStack(Block.SANDSTONE), "##", "##", '#', Block.SAND);
	}
}
