package com.periut.retroapi.register.block;

import net.minecraft.world.World;

/**
 * A block whose emitted light depends on where it is (its block entity or meta), like Forge's
 * {@code getLightValue(world, x, y, z)}. Beta's light engine reads {@code Block.BLOCKS_LIGHT_LUMINANCE[id]};
 * RetroAPI asks this instead wherever the engine looks up a block's light emission.
 *
 * <p>The engine only recomputes light when asked: after the value changes without a block change (a furnace
 * lighting up, say), call {@code world.queueLightUpdate(LightType.BLOCK, x, y, z, x, y, z)} on each side that
 * renders it (the server does not send light to clients, so a multiplayer client must queue its own update,
 * e.g. when the block entity's sync data arrives).
 *
 * <pre>{@code
 * class MyLamp extends BlockWithEntity implements RetroPositionalLuminance {
 *     public int getLuminance(World world, int x, int y, int z) {
 *         return world.getBlockEntity(x, y, z) instanceof MyLampEntity lamp && lamp.on ? 15 : 0;
 *     }
 * }
 * }</pre>
 */
public interface RetroPositionalLuminance {
	/** Light emitted at this position, 0 to 15. */
	int getLuminance(World world, int x, int y, int z);

	/**
	 * The luminance table the engine should index with {@code id} at a position: the vanilla table, or (for a
	 * positional block) a small array whose {@code [id]} holds this position's value. Lets the light-engine mixins
	 * swap the array read without MixinExtras expressions.
	 */
	static int[] table(int[] vanilla, World world, int id, int x, int y, int z) {
		if (world != null && id > 0 && id < net.minecraft.block.Block.BLOCKS.length
			&& net.minecraft.block.Block.BLOCKS[id] instanceof RetroPositionalLuminance positional) {
			int[] table = new int[id + 1];
			table[id] = Math.max(0, Math.min(15, positional.getLuminance(world, x, y, z)));
			return table;
		}
		return vanilla;
	}
}
