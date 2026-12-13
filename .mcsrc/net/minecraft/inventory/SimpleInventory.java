package net.minecraft.inventory;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

@Environment(EnvType.CLIENT)
public class SimpleInventory implements Inventory {
	private String name;
	private int size;
	private ItemStack[] stacks;
	private List<InventoryListener> listeners;

	public SimpleInventory(String name, int size) {
		this.name = name;
		this.size = size;
		this.stacks = new ItemStack[size];
	}

	@Override
	public ItemStack getStack(int slot) {
		return this.stacks[slot];
	}

	@Override
	public ItemStack removeStack(int slot, int amount) {
		if (this.stacks[slot] != null) {
			if (this.stacks[slot].count <= amount) {
				ItemStack itemStack3 = this.stacks[slot];
				this.stacks[slot] = null;
				this.markDirty();
				return itemStack3;
			}

			ItemStack itemStack4 = this.stacks[slot].split(amount);
			if (this.stacks[slot].count == 0) {
				this.stacks[slot] = null;
			}

			this.markDirty();
			return itemStack4;
		} else {
			return null;
		}
	}

	@Override
	public void setStack(int slot, ItemStack stack) {
		this.stacks[slot] = stack;
		if (stack != null && stack.count > this.getMaxCountPerStack()) {
			stack.count = this.getMaxCountPerStack();
		}

		this.markDirty();
	}

	@Override
	public int size() {
		return this.size;
	}

	@Override
	public String getName() {
		return this.name;
	}

	@Override
	public int getMaxCountPerStack() {
		return 64;
	}

	@Override
	public void markDirty() {
		if (this.listeners != null) {
			for (int i = 0; i < this.listeners.size(); i++) {
				this.listeners.get(i).onInventoryChanged(this);
			}
		}
	}

	@Override
	public boolean canPlayerUse(PlayerEntity player) {
		return true;
	}
}
