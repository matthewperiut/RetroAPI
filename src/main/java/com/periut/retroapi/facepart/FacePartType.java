package com.periut.retroapi.facepart;

import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

/**
 * One kind of face part (a cover, a panel), registered by the mod that provides it with
 * {@link RetroFaceParts#register}. Hosts only store an id and an NBT compound per face; everything else about
 * the part is asked here. Common code: no client classes (rendering is {@code facepart.client.FacePartRenderer}).
 */
public interface FacePartType {
	/** The part's boxes in block-local coordinates, each {@code {x0, y0, z0, x1, y1, z1}}. */
	float[][] getBoxes(int side, NbtCompound data);

	/** True when the part leaves the middle of its face open, so the host still connects through it. */
	boolean isHollow(int side, NbtCompound data);

	/** What the part becomes as items when it comes off, alone or with its host. */
	List<ItemStack> getDrops(int side, NbtCompound data);

	/** Breaking speed for this part alone, as {@code Block.getHardness(PlayerEntity)}; negative = the host block's. */
	default float getHardness(PlayerEntity player, int side, NbtCompound data) {
		return -1.0F;
	}

	/**
	 * Right-click on the part, both sides (change world state only when {@code !world.isRemote}, then call
	 * {@link FacePartHost#onFacePartsChanged}). True when it was handled: the host's own use is skipped.
	 */
	default boolean onUse(World world, int x, int y, int z, FacePartHost host, int side, PlayerEntity player) {
		return false;
	}

	/**
	 * True for the item that places this kind of part. A host whose right-click does something (opens a GUI)
	 * lets such an item through ({@link RetroFaceParts#isPartItem}), so the item's own placement runs.
	 */
	default boolean isPlacementItem(ItemStack stack) {
		return false;
	}
}
