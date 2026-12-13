package net.minecraft.inventory;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

public class CraftingResultInventory implements Inventory {
	private ItemStack[] stacks = new ItemStack[1];

	@Override
	public int size() {
		return 1;
	}

	@Override
	public ItemStack getStack(int slot) {
		return this.stacks[slot];
	}

	@Override
	public String getName() {
		return "Result";
	}

	@Override
	public ItemStack removeStack(int slot, int amount) {
		if (this.stacks[slot] != null) {
			ItemStack itemStack = this.stacks[slot];
			this.stacks[slot] = null;
			return itemStack;
		} else {
			return null;
		}
	}

	@Override
	public void setStack(int slot, ItemStack stack) {
		this.stacks[slot] = stack;
	}

	@Override
	public int getMaxCountPerStack() {
		return 64;
	}

	@Override
	public void markDirty() {
	}

	@Override
	public boolean canPlayerUse(PlayerEntity player) {
		return true;
	}
}
