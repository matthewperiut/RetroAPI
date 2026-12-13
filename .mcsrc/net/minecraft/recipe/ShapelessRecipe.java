package net.minecraft.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;

public class ShapelessRecipe implements CraftingRecipe {
	private final ItemStack output;
	private final List<ItemStack> input;

	public ShapelessRecipe(ItemStack output, List<ItemStack> input) {
		this.output = output;
		this.input = input;
	}

	@Override
	public ItemStack getOutput() {
		return this.output;
	}

	@Override
	public boolean matches(CraftingInventory craftingInventory) {
		ArrayList arrayList = new ArrayList<>(this.input);

		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 3; j++) {
				ItemStack itemStack5 = craftingInventory.getStack(j, i);
				if (itemStack5 != null) {
					int k = 0;

					for (ItemStack itemStack8 : arrayList) {
						if (itemStack5.itemId == itemStack8.itemId && (itemStack8.getDamage() == -1 || itemStack5.getDamage() == itemStack8.getDamage())) {
							k = 1;
							arrayList.remove(itemStack8);
							break;
						}
					}

					if (k == 0) {
						return false;
					}
				}
			}
		}

		return arrayList.isEmpty();
	}

	@Override
	public ItemStack craft(CraftingInventory craftingInventory) {
		return this.output.copy();
	}

	@Override
	public int getSize() {
		return this.input.size();
	}
}
