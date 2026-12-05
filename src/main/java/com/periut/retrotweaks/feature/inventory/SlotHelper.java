package com.periut.retrotweaks.feature.inventory;

import com.periut.retrotweaks.compat.ApiBridge;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.SmeltingRecipeManager;
import net.minecraft.screen.slot.Slot;

/** Slot questions the inventory tweaks need to answer, plus the two furnace lookups. */
public final class SlotHelper {

	private SlotHelper() {}

	/** True when the slot holds a stack of the same item and damage. */
	public static boolean isItemInSlot(ItemStack stack, Slot slot) {
		ItemStack inSlot = slot.getStack();
		return inSlot != null && stack.isItemEqual(inSlot);
	}

	/**
	 * How the stack would fit: {@code 1} empty slot, {@code 0} same item with room,
	 * {@code -1} no room.
	 */
	public static int canItemFitInSlot(ItemStack stack, Slot slot) {
		ItemStack inSlot = slot.getStack();
		if (inSlot == null) return 1;
		if (!stack.isItemEqual(inSlot)) return -1;
		return inSlot.count == inSlot.getMaxCount() ? -1 : 0;
	}

	/**
	 * What this stack smelts into, or null if it is not a smelting input. StationAPI is asked first
	 * when present, because recipes registered through it never reach vanilla's table.
	 */
	public static ItemStack getSmeltingResult(ItemStack stack) {
		if (stack == null) return null;
		ItemStack fromApi = ApiBridge.smeltingResult(stack);
		if (fromApi != null) return fromApi;
		return SmeltingRecipeManager.getInstance().craft(stack.itemId);
	}

	/**
	 * How long this stack burns for, or 0 if it is not fuel. Asks the furnace's own table (via
	 * {@link ApiBridge#fuelTime}), so anything mixed into it - RetroTweaks' extra wooden items
	 * included - counts.
	 */
	public static int getFuelTime(ItemStack stack) {
		return stack == null ? 0 : ApiBridge.fuelTime(stack);
	}
}
