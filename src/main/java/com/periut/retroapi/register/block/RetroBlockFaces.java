package com.periut.retroapi.register.block;

import net.minecraft.world.BlockView;

/**
 * Where a block made of several boxes has faces, for connected textures: beta knows a block only by one box,
 * so a stair looks like a full cube and its step's faces at half depth would never join the next stair's.
 * Without this, a block counts by its whole-shape bounds. Asked on the chunk mesher threads: read only the view.
 */
public interface RetroBlockFaces {

	/**
	 * Whether the block at {@code x, y, z} draws a face on side {@code face} (vanilla index: 0 bottom, 1 top,
	 * 2 -Z, 3 +Z, 4 -X, 5 +X) lying at {@code plane}, its coordinate in the cell along that side's axis
	 * (1.0 for a full block's top, 0.5 for a stair step's top).
	 */
	boolean hasFace(BlockView view, int x, int y, int z, int face, double plane);
}
