package net.minecraft.inventory;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

public interface Inventory {
	int size();

	ItemStack getStack(int slot);

	ItemStack removeStack(int slot, int amount);

	void setStack(int slot, ItemStack stack);

	String getName();

	int getMaxCountPerStack();

	void markDirty();

	boolean canPlayerUse(PlayerEntity player);
}
