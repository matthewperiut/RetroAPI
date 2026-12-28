package com.periut.retroapi.netsync.client;

import net.minecraft.client.Minecraft;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;

/**
 * The client's real block entity or entity behind the open container screen. Its slots are the server's window
 * packets' business while the screen is open: a state update must not put older contents back over them.
 */
public final class OpenTarget {
	private OpenTarget() {}

	private static Object target;

	public static void set(Object open) {
		target = open;
	}

	/** Runs a state update, keeping the slots of {@code updated} when its screen is open. */
	public static void keepingSlots(Minecraft minecraft, Object updated, Runnable update) {
		if (minecraft.player == null || minecraft.player.currentScreenHandler == minecraft.player.playerScreenHandler) {
			target = null;
		}
		if (updated != target || !(updated instanceof Inventory inventory)) {
			update.run();
			return;
		}
		ItemStack[] slots = new ItemStack[inventory.size()];
		for (int i = 0; i < slots.length; i++) slots[i] = inventory.getStack(i);
		update.run();
		for (int i = 0; i < Math.min(slots.length, inventory.size()); i++) inventory.setStack(i, slots[i]);
	}
}
