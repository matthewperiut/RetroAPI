package com.periut.retroapi.gamemode;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * A block that says what pick-block (middle click) gives for it, when that is not its own item or
 * depends on its block entity: a pipe picks as the pipe it holds. Read by creative pick-block.
 */
public interface PickableBlock {
	/** The stack picked for the block at this position, or null to fall back to the default. */
	ItemStack getPickedStack(World world, int x, int y, int z);
}
