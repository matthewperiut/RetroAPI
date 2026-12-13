package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public class FarmlandBlock extends Block {
	protected FarmlandBlock(int id) {
		super(id, Material.SOIL);
		this.textureId = 87;
		this.setTickRandomly(true);
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.9375F, 1.0F);
		this.setOpacity(255);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return Box.createCached(x + 0, y + 0, z + 0, x + 1, y + 1, z + 1);
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Override
	public int getTexture(int side, int meta) {
		if (side == 1 && meta > 0) {
			return this.textureId - 1;
		} else {
			return side == 1 ? this.textureId : 2;
		}
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (random.nextInt(5) == 0) {
			if (!this.isWaterNearby(world, x, y, z) && !world.isRaining(x, y + 1, z)) {
				int i = world.getBlockMeta(x, y, z);
				if (i > 0) {
					world.setBlockMeta(x, y, z, i - 1);
				} else if (!this.hasCrop(world, x, y, z)) {
					world.setBlock(x, y, z, Block.DIRT.id);
				}
			} else {
				world.setBlockMeta(x, y, z, 7);
			}
		}
	}

	@Override
	public void onSteppedOn(World world, int x, int y, int z, Entity entity) {
		if (world.random.nextInt(4) == 0) {
			world.setBlock(x, y, z, Block.DIRT.id);
		}
	}

	private boolean hasCrop(World world, int x, int y, int z) {
		int i = 0;

		for (int j = x - i; j <= x + i; j++) {
			for (int k = z - i; k <= z + i; k++) {
				if (world.getBlockId(j, y + 1, k) == Block.WHEAT.id) {
					return true;
				}
			}
		}

		return false;
	}

	private boolean isWaterNearby(World world, int x, int y, int z) {
		for (int i = x - 4; i <= x + 4; i++) {
			for (int j = y; j <= y + 1; j++) {
				for (int k = z - 4; k <= z + 4; k++) {
					if (world.getMaterial(i, j, k) == Material.WATER) {
						return true;
					}
				}
			}
		}

		return false;
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		super.neighborUpdate(world, x, y, z, id);
		Material material = world.getMaterial(x, y + 1, z);
		if (material.isSolid()) {
			world.setBlock(x, y, z, Block.DIRT.id);
		}
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Block.DIRT.getDroppedItemId(0, random);
	}
}
