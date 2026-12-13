package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public class LadderBlock extends Block {
	protected LadderBlock(int id, int textureId) {
		super(id, textureId, Material.PISTON_BREAKABLE);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z);
		float f = 0.125F;
		if (i == 2) {
			this.setBoundingBox(0.0F, 0.0F, 1.0F - f, 1.0F, 1.0F, 1.0F);
		}

		if (i == 3) {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, f);
		}

		if (i == 4) {
			this.setBoundingBox(1.0F - f, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		}

		if (i == 5) {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, f, 1.0F, 1.0F);
		}

		return super.getCollisionShape(world, x, y, z);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public Box getBoundingBox(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z);
		float f = 0.125F;
		if (i == 2) {
			this.setBoundingBox(0.0F, 0.0F, 1.0F - f, 1.0F, 1.0F, 1.0F);
		}

		if (i == 3) {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, f);
		}

		if (i == 4) {
			this.setBoundingBox(1.0F - f, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		}

		if (i == 5) {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, f, 1.0F, 1.0F);
		}

		return super.getBoundingBox(world, x, y, z);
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
		return 8;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		if (world.shouldSuffocate(x - 1, y, z)) {
			return true;
		} else if (world.shouldSuffocate(x + 1, y, z)) {
			return true;
		} else {
			return world.shouldSuffocate(x, y, z - 1) ? true : world.shouldSuffocate(x, y, z + 1);
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z, int direction) {
		int i = world.getBlockMeta(x, y, z);
		if ((i == 0 || direction == 2) && world.shouldSuffocate(x, y, z + 1)) {
			i = 2;
		}

		if ((i == 0 || direction == 3) && world.shouldSuffocate(x, y, z - 1)) {
			i = 3;
		}

		if ((i == 0 || direction == 4) && world.shouldSuffocate(x + 1, y, z)) {
			i = 4;
		}

		if ((i == 0 || direction == 5) && world.shouldSuffocate(x - 1, y, z)) {
			i = 5;
		}

		world.setBlockMeta(x, y, z, i);
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		int i = world.getBlockMeta(x, y, z);
		int j = 0;
		if (i == 2 && world.shouldSuffocate(x, y, z + 1)) {
			j = 1;
		}

		if (i == 3 && world.shouldSuffocate(x, y, z - 1)) {
			j = 1;
		}

		if (i == 4 && world.shouldSuffocate(x + 1, y, z)) {
			j = 1;
		}

		if (i == 5 && world.shouldSuffocate(x - 1, y, z)) {
			j = 1;
		}

		if (j == 0) {
			this.dropStacks(world, x, y, z, i);
			world.setBlock(x, y, z, 0);
		}

		super.neighborUpdate(world, x, y, z, id);
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 1;
	}
}
