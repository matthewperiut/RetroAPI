package com.periut.retroapi.register.block;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

/**
 * A block that still gets its right-click (use) when a sneaking player holds an item. RetroTweaks'
 * "Shift Placing" otherwise skips the use so the held block is placed against it, which breaks blocks
 * whose sneak-click is the action itself (a ComputerCraft disk drive taking a floppy, say).
 *
 * <p>Asked on both sides with the same state, so client and server agree:
 *
 * <pre>{@code
 * class MyDrive extends Block implements RetroSneakUse {
 *     public boolean useWhileSneaking(World world, int x, int y, int z, PlayerEntity player) {
 *         return player.getHand().itemId == MyItems.FLOPPY.id;
 *     }
 * }
 * }</pre>
 */
public interface RetroSneakUse {
	/** True to run this block's use for this sneaking player instead of placing the held item. */
	boolean useWhileSneaking(World world, int x, int y, int z, PlayerEntity player);

	/** Whether Shift Placing should leave the block at this position alone. */
	static boolean wants(World world, int blockId, int x, int y, int z, PlayerEntity player) {
		return blockId > 0 && blockId < Block.BLOCKS.length
			&& Block.BLOCKS[blockId] instanceof RetroSneakUse sneak && sneak.useWhileSneaking(world, x, y, z, player);
	}
}
