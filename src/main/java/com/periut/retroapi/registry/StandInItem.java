package com.periut.retroapi.registry;

import net.minecraft.item.Item;

/**
 * Holds an item number nothing else holds, because the game crashes on a stack of such a number. A server before 0.5.8
 * says which of its numbers is which content only after the login inventory; what arrives before gets one of these,
 * until {@link IdAssigner#applyFromNetwork} moves the content there.
 */
public final class StandInItem extends Item {
	private StandInItem(int id) {
		super(id - 256);
	}

	/** Makes sure item number {@code id} (as a stack holds it) is an item. */
	public static void hold(int id) {
		if (id >= 256 && id < Item.ITEMS.length && Item.ITEMS[id] == null) new StandInItem(id);
	}

	/** Another world or server: its numbers are other ones. */
	public static void clear() {
		for (int i = 0; i < Item.ITEMS.length; i++) {
			if (Item.ITEMS[i] instanceof StandInItem) Item.ITEMS[i] = null;
		}
	}
}
