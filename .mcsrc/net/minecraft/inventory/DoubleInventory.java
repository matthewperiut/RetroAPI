package net.minecraft.inventory;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

public class DoubleInventory implements Inventory {
	private String name;
	private Inventory first;
	private Inventory second;

	public DoubleInventory(String name, Inventory first, Inventory second) {
		this.name = name;
		this.first = first;
		this.second = second;
	}

	@Override
	public int size() {
		return this.first.size() + this.second.size();
	}

	@Override
	public String getName() {
		return this.name;
	}

	@Override
	public ItemStack getStack(int slot) {
		return slot >= this.first.size() ? this.second.getStack(slot - this.first.size()) : this.first.getStack(slot);
	}

	@Override
	public ItemStack removeStack(int slot, int amount) {
		return slot >= this.first.size() ? this.second.removeStack(slot - this.first.size(), amount) : this.first.removeStack(slot, amount);
	}

	@Override
	public void setStack(int slot, ItemStack stack) {
		if (slot >= this.first.size()) {
			this.second.setStack(slot - this.first.size(), stack);
		} else {
			this.first.setStack(slot, stack);
		}
	}

	@Override
	public int getMaxCountPerStack() {
		return this.first.getMaxCountPerStack();
	}

	@Override
	public void markDirty() {
		this.first.markDirty();
		this.second.markDirty();
	}

	@Override
	public boolean canPlayerUse(PlayerEntity player) {
		return this.first.canPlayerUse(player) && this.second.canPlayerUse(player);
	}
}
