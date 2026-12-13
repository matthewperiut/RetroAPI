package net.minecraft.recipe;

import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;

public class ShapedRecipe implements CraftingRecipe {
	private int width;
	private int height;
	private ItemStack[] input;
	private ItemStack output;
	public final int outputId;

	public ShapedRecipe(int width, int height, ItemStack[] input, ItemStack output) {
		this.outputId = output.itemId;
		this.width = width;
		this.height = height;
		this.input = input;
		this.output = output;
	}

	@Override
	public ItemStack getOutput() {
		return this.output;
	}

	@Override
	public boolean matches(CraftingInventory craftingInventory) {
		for (int i = 0; i <= 3 - this.width; i++) {
			for (int j = 0; j <= 3 - this.height; j++) {
				if (this.matchesPattern(craftingInventory, i, j, true)) {
					return true;
				}

				if (this.matchesPattern(craftingInventory, i, j, false)) {
					return true;
				}
			}
		}

		return false;
	}

	private boolean matchesPattern(CraftingInventory inv, int offsetX, int offsetY, boolean flipped) {
		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 3; j++) {
				int k = i - offsetX;
				int l = j - offsetY;
				Object object9 = null;
				if (k >= 0 && l >= 0 && k < this.width && l < this.height) {
					if (flipped) {
						object9 = this.input[this.width - k - 1 + l * this.width];
					} else {
						object9 = this.input[k + l * this.width];
					}
				}

				ItemStack itemStack13 = inv.getStack(i, j);
				if (itemStack13 != null || object9 != null) {
					if (itemStack13 == null && object9 != null || itemStack13 != null && object9 == null) {
						return false;
					}

					if (((ItemStack)object9).itemId != itemStack13.itemId) {
						return false;
					}

					if (((ItemStack)object9).getDamage() != -1 && ((ItemStack)object9).getDamage() != itemStack13.getDamage()) {
						return false;
					}
				}
			}
		}

		return true;
	}

	@Override
	public ItemStack craft(CraftingInventory craftingInventory) {
		return new ItemStack(this.output.itemId, this.output.count, this.output.getDamage());
	}

	@Override
	public int getSize() {
		return this.width * this.height;
	}
}
