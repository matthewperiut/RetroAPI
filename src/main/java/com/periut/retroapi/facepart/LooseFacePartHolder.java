package com.periut.retroapi.facepart;

import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * A part mod's own block that holds nothing but parts (RedPower's cover-only block), registered with
 * {@link RetroFaceParts#registerLooseHolder}. Lets parts move between it and a {@link FacePartHost}:
 * <ul>
 *   <li>a {@link FacePartHostItem} used on such a block replaces it with the host, keeping the parts;</li>
 *   <li>a host broken by itself ({@link RetroFaceParts#dropAll}) leaves its parts behind as such a block.</li>
 * </ul>
 */
public interface LooseFacePartHolder {
	/**
	 * The parts of the block at a position, as fresh face parts, when it is one of this holder's blocks and
	 * every part in it could sit on a host's face; null otherwise (not ours, empty, or a part that cannot move:
	 * then a host item is refused there as usual).
	 */
	FaceParts read(BlockView view, int x, int y, int z);

	/** Removes the block {@link #read} described, dropping nothing (its parts are moving). Server side. */
	void clear(World world, int x, int y, int z);

	/**
	 * Puts a block of this holder's in the empty space at a position holding those of {@code parts} it can,
	 * and returns the mask ({@code 1 << side}) of the sides it took; RetroAPI drops the rest. Server side.
	 */
	int place(World world, int x, int y, int z, FaceParts parts);
}
