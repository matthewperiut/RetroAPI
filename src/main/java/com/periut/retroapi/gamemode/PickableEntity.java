package com.periut.retroapi.gamemode;

import net.minecraft.item.ItemStack;

/**
 * A modded entity that says what pick-block (middle click) gives for it, like a minecart or boat gives
 * its item. Read by {@link PickedEntityItems} (creative pick) and RetroTweaks' survival pick-block fix.
 */
public interface PickableEntity {
	/** The stack picked for this entity, or null for nothing. */
	ItemStack getPickedStack();
}
