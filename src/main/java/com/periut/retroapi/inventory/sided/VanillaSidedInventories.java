package com.periut.retroapi.inventory.sided;

import com.periut.retroapi.util.RetroDirection;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;

/**
 * Side rules for vanilla block entities, matching what Forge patched into them. Done as a view rather
 * than a mixin: nothing in vanilla moves items per side, so only {@link SidedInventories} needs to see them.
 * Only the furnace was sided in Forge; chests and dispensers stay plain inventories.
 */
final class VanillaSidedInventories {

	private VanillaSidedInventories() {
	}

	static Inventory wrap(Inventory inventory) {
		return inventory instanceof FurnaceBlockEntity furnace ? new FurnaceSides(furnace) : inventory;
	}

	/** Forge's TileEntityFurnace: bottom reaches fuel (slot 1), top the input (slot 0), the four sides the output (slot 2). */
	record FurnaceSides(FurnaceBlockEntity furnace) implements SidedInventory {
		@Override
		public int getSideStartSlot(RetroDirection side) {
			if (side == RetroDirection.DOWN) return 1;
			if (side == RetroDirection.UP) return 0;
			return side == null ? 0 : 2;
		}

		@Override
		public int getSideSlotCount(RetroDirection side) {
			return side == null ? 3 : 1;
		}

		@Override public int size() { return furnace.size(); }
		@Override public ItemStack getStack(int slot) { return furnace.getStack(slot); }
		@Override public ItemStack removeStack(int slot, int amount) { return furnace.removeStack(slot, amount); }
		@Override public void setStack(int slot, ItemStack stack) { furnace.setStack(slot, stack); }
		@Override public String getName() { return furnace.getName(); }
		@Override public int getMaxCountPerStack() { return furnace.getMaxCountPerStack(); }
		@Override public void markDirty() { furnace.markDirty(); }
		@Override public boolean canPlayerUse(PlayerEntity player) { return furnace.canPlayerUse(player); }
	}
}
