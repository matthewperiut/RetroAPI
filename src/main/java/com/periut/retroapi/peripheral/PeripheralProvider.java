package com.periut.retroapi.peripheral;

import com.periut.retroapi.util.RetroDirection;
import net.minecraft.world.World;

/** Returns the peripheral for one side of the block at x, y, z, or null if it has none there. */
@FunctionalInterface
public interface PeripheralProvider {
	/** @param side the face the computer touches, or null for any side */
	Peripheral find(World world, int x, int y, int z, RetroDirection side);
}
