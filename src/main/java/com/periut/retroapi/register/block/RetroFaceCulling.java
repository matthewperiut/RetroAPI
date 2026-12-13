package com.periut.retroapi.register.block;

import net.minecraft.world.BlockView;

/**
 * Modern face culling for a block that beta's own test cannot see past: beta hides a face only against a full
 * opaque cube. Implement this and the block's neighbours ask it instead, so a glass block under a glass slab, or
 * stone under a stone stair's flat bottom, stops drawing the face nobody can see.
 *
 * <p>Asked by RetroAPI from {@code Block.isSideVisible}, on the chunk mesher threads too: read only the view.
 */
public interface RetroFaceCulling {

	/**
	 * Whether this block, at {@code x, y, z}, hides the face of the block at {@code ox, oy, oz} that touches its
	 * own side {@code face} (vanilla index: 0 bottom, 1 top, 2 -Z, 3 +Z, 4 -X, 5 +X). Modern's rule: yes when
	 * this side is a full face and solid, or the same see-through material as the other block (glass on glass).
	 */
	boolean hidesFace(BlockView view, int x, int y, int z, int face, int ox, int oy, int oz);
}
