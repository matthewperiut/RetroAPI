package com.periut.retroapi.parts;

import java.util.ArrayList;
import java.util.Random;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * The one block every multi-part position uses (BuildCraft's {@code BlockGenericPipe}, without the pipe
 * specifics). It forwards to its {@link PartHostBlockEntity}: collision and outline come from the parts'
 * boxes, neighbour changes reach every part, and breaking the block drops every part.
 *
 * <p>Breaking it by hand removes all parts at once. Picking out the one part the player is looking at is
 * not done yet.
 */
public class PartHostBlock extends BlockWithEntity {
	public PartHostBlock(int id) {
		super(id, Material.GLASS);
	}

	@Override
	protected BlockEntity createBlockEntity() {
		return new PartHostBlockEntity();
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	/** The block itself drops nothing; each part drops its own item. */
	@Override
	public int getDroppedItemCount(Random random) {
		return 0;
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		// Runs on the server after the id is already changed but before the entity is removed.
		if (world.getBlockEntity(x, y, z) instanceof PartHostBlockEntity host) {
			for (Part part : host.takeAll()) {
				ItemStack stack = part.getDrop();
				if (stack != null) {
					dropStack(world, x, y, z, stack);
				}
			}
		}
		super.onBreak(world, x, y, z);
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (world.getBlockEntity(x, y, z) instanceof PartHostBlockEntity host) {
			host.neighborUpdate();
		}
	}

	@Override
	public void updateBoundingBox(BlockView view, int x, int y, int z) {
		double minX = 1, minY = 1, minZ = 1, maxX = 0, maxY = 0, maxZ = 0;
		if (view.getBlockEntity(x, y, z) instanceof PartHostBlockEntity host) {
			for (Part part : host.getParts()) {
				Box box = part.getBoundingBox();
				minX = Math.min(minX, box.minX);
				minY = Math.min(minY, box.minY);
				minZ = Math.min(minZ, box.minZ);
				maxX = Math.max(maxX, box.maxX);
				maxY = Math.max(maxY, box.maxY);
				maxZ = Math.max(maxZ, box.maxZ);
			}
		}
		if (minX > maxX) {
			setBoundingBox(0, 0, 0, 1, 1, 1);
		} else {
			setBoundingBox((float) minX, (float) minY, (float) minZ, (float) maxX, (float) maxY, (float) maxZ);
		}
	}

	/** One collision box per part, so an entity can stand between two face parts. */
	@Override
	public void addIntersectingBoundingBox(World world, int x, int y, int z, Box box, ArrayList<Box> boxes) {
		if (!(world.getBlockEntity(x, y, z) instanceof PartHostBlockEntity host) || host.getParts().isEmpty()) {
			super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
			return;
		}
		for (Part part : host.getParts()) {
			Box local = part.getBoundingBox();
			Box placed = Box.createCached(x + local.minX, y + local.minY, z + local.minZ,
				x + local.maxX, y + local.maxY, z + local.maxZ);
			if (box.intersects(placed)) {
				boxes.add(placed);
			}
		}
	}

	static void dropAt(World world, int x, int y, int z, ItemStack stack) {
		((PartHostBlock) RetroParts.hostBlock()).dropStack(world, x, y, z, stack);
	}
}
