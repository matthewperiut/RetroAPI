package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public class CactusBlock extends Block {
	protected CactusBlock(int id, int textureId) {
		super(id, textureId, Material.CACTUS);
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
	public Box getCollisionShape(World world, int x, int y, int z) {
		float f = 0.0625F;
		return Box.createCached(x + f, y, z + f, x + 1 - f, y + 1 - f, z + 1 - f);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public Box getBoundingBox(World world, int x, int y, int z) {
		float f = 0.0625F;
		return Box.createCached(x + f, y, z + f, x + 1 - f, y + 1, z + 1 - f);
	}

	@Override
	public int getTexture(int side) {
		if (side == 1) {
			return this.textureId - 1;
		} else {
			return side == 0 ? this.textureId + 1 : this.textureId;
		}
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 13;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return !super.canPlaceAt(world, x, y, z) ? false : this.canGrow(world, x, y, z);
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (!this.canGrow(world, x, y, z)) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
		}
	}

	@Override
	public boolean canGrow(World world, int x, int y, int z) {
		if (world.getMaterial(x - 1, y, z).isSolid()) {
			return false;
		}

		if (world.getMaterial(x + 1, y, z).isSolid()) {
			return false;
		}

		if (world.getMaterial(x, y, z - 1).isSolid()) {
			return false;
		}

		if (world.getMaterial(x, y, z + 1).isSolid()) {
			return false;
		}

		int i = world.getBlockId(x, y - 1, z);
		return i == Block.CACTUS.id || i == Block.SAND.id;
	}

	@Override
	public void onEntityCollision(World world, int x, int y, int z, Entity entity) {
		entity.damage(null, 1);
	}
}
