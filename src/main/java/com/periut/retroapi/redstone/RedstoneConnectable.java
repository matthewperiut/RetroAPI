package com.periut.retroapi.redstone;

import net.minecraft.world.BlockView;

/**
 * Decides whether redstone dust connects to a block. RetroAPI's form of Forge's
 * {@code IConnectRedstone}; register it with {@link RedstoneConnect}.
 */
@FunctionalInterface
public interface RedstoneConnectable {
	/**
	 * @param view the world, or a render region when called from chunk rendering
	 * @param side direction from the dust to this block, as vanilla {@code RedstoneWireBlock.shouldConnectTo}
	 *             passes it: 0 = +Z, 1 = -X, 2 = -Z, 3 = +X, -1 = the dust is one block above or below.
	 *             Same numbering as Forge's {@code IConnectRedstone}.
	 */
	boolean canConnectRedstone(BlockView view, int x, int y, int z, int side);
}
