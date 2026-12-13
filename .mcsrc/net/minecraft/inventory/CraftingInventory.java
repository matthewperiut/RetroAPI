package net.minecraft.inventory;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;

public class CraftingInventory implements Inventory {
	private ItemStack[] stacks;
	private int width;
	private ScreenHandler handler;

	public CraftingInventory(ScreenHandler handler, int width, int height) {
		int i = width * height;
		this.stacks = new ItemStack[i];
		this.handler = handler;
		this.width = width;
	}

	@Override
	public int size() {
		return this.stacks.length;
	}

	@Override
	public ItemStack getStack(int slot) {
		return slot >= this.size() ? null : this.stacks[slot];
	}

	public ItemStack getStack(int x, int y) {
		if (x >= 0 && x < this.width) {
			int i = x + y * this.width;
			return this.getStack(i);
		} else {
			return null;
		}
	}

	@Override
	public String getName() {
		return "Crafting";
	}

	@Override
	public ItemStack removeStack(int slot, int amount) {
		if (this.stacks[slot] != null) {
			if (this.stacks[slot].count <= amount) {
				ItemStack itemStack3 = this.stacks[slot];
				this.stacks[slot] = null;
				this.handler.onSlotUpdate(this);
				return itemStack3;
			}

			ItemStack itemStack4 = this.stacks[slot].split(amount);
			if (this.stacks[slot].count == 0) {
				this.stacks[slot] = null;
			}

			this.handler.onSlotUpdate(this);
			return itemStack4;
		} else {
			return null;
		}
	}

	@Override
	public void setStack(int slot, ItemStack stack) {
		this.stacks[slot] = stack;
		this.handler.onSlotUpdate(this);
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
