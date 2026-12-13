package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public class SugarCaneBlock extends Block {
	protected SugarCaneBlock(int id, int textureId) {
		super(id, Material.PLANT);
		this.textureId = textureId;
		float f = 0.375F;
		this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, 1.0F, 0.5F + f);
		this.setTickRandomly(true);
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (world.isAir(x, y + 1, z)) {
			int i = 1;

			while (world.getBlockId(x, y - i, z) == this.id) {
				i++;
			}

			if (i < 3) {
				int j = world.getBlockMeta(x, y, z);
				if (j == 15) {
					world.setBlock(x, y + 1, z, this.id);
					world.setBlockMeta(x, y, z, 0);
				} else {
					world.setBlockMeta(x, y, z, j + 1);
				}
			}
		}
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		int i = world.getBlockId(x, y - 1, z);
		if (i == this.id) {
			return true;
		} else if (i != Block.GRASS_BLOCK.id && i != Block.DIRT.id) {
			return false;
		} else if (world.getMaterial(x - 1, y - 1, z) == Material.WATER) {
			return true;
		} else if (world.getMaterial(x + 1, y - 1, z) == Material.WATER) {
			return true;
		} else {
			return world.getMaterial(x, y - 1, z - 1) == Material.WATER ? true : world.getMaterial(x, y - 1, z + 1) == Material.WATER;
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		this.breakIfCannotGrow(world, x, y, z);
	}

	protected final void breakIfCannotGrow(World world, int x, int y, int z) {
		if (!this.canGrow(world, x, y, z)) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
		}
	}

	@Override
	public boolean canGrow(World world, int x, int y, int z) {
		return this.canPlaceAt(world, x, y, z);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return null;
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Item.SUGAR_CANE.id;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 1;
	}
}
