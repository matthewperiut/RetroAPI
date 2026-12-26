package com.periut.retrotweaks.feature.inventory;

import com.periut.retroapi.component.ComponentMerge;
import com.periut.retroapi.register.recipe.RetroRecipes;
import com.periut.retrotweaks.compat.ApiBridge;

import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

/** Slot questions the inventory tweaks need to answer, plus the two furnace lookups. */
public final class SlotHelper {

	private SlotHelper() {}

	/** Same item, damage and component data: what a click would merge instead of swapping. */
	public static boolean isSameItem(ItemStack a, ItemStack b) {
		return a.isItemEqual(b) && ComponentMerge.sameComponents(a, b);
	}

	/** A copy with another count, or null for none. A stack built from id and damage would lose its component data. */
	public static ItemStack withCount(ItemStack stack, int count) {
		if (count == 0) return null;
		ItemStack copy = stack.copy();
		copy.count = count;
		return copy;
	}

	/** True when the slot holds a stack of the same item and damage. */
	public static boolean isItemInSlot(ItemStack stack, Slot slot) {
		ItemStack inSlot = slot.getStack();
		return inSlot != null && isSameItem(stack, inSlot);
	}

	/**
	 * How the stack would fit: {@code 1} empty slot, {@code 0} same item with room,
	 * {@code -1} no room.
	 */
	public static int canItemFitInSlot(ItemStack stack, Slot slot) {
		ItemStack inSlot = slot.getStack();
		if (inSlot == null) return 1;
		if (!isSameItem(stack, inSlot)) return -1;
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
		// Not vanilla's lookup by id alone: ores that share an id have a recipe per metadata.
		return RetroRecipes.getSmeltingResult(stack);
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
