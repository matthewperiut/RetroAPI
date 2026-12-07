package com.periut.retroapi.inventory.sided;

import com.periut.retroapi.util.RetroDirection;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;

/**
 * An inventory that answers per face: which slot range a side reaches, and whether a given slot accepts or
 * gives up an item through that side. The beta form of Forge's {@code forge.ISidedInventory}
 * ({@code getStartInventorySide} / {@code getSizeInventorySide}), plus the per-slot checks later Forge added.
 *
 * <p>{@code side} is the face of THIS block being accessed (a pipe east of the block passes
 * {@link RetroDirection#EAST}). A side may be {@code null} for "no particular side"; implementations should
 * then return their whole range. Port Forge's {@code int side} with {@link RetroDirection#fromFace(int)}.
 *
 * <p>Do not move items yourself; call {@link SidedInventories#insert} / {@link SidedInventories#extract}, which
 * apply these rules.
 */
public interface SidedInventory extends Inventory {

	/** First slot reachable from {@code side}. Forge: {@code getStartInventorySide}. */
	int getSideStartSlot(RetroDirection side);

	/** Number of slots reachable from {@code side}; 0 or less means none. Forge: {@code getSizeInventorySide}. */
	int getSideSlotCount(RetroDirection side);

	/** Whether {@code stack} may go into {@code slot} through {@code side}. Default: yes. */
	default boolean canInsertItem(int slot, ItemStack stack, RetroDirection side) {
		return true;
	}

	/** Whether {@code stack} (the slot's current contents) may leave {@code slot} through {@code side}. Default: yes. */
	default boolean canExtractItem(int slot, ItemStack stack, RetroDirection side) {
		return true;
	}
}
