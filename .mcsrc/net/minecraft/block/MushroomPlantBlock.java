package net.minecraft.block;

import java.util.Random;
import net.minecraft.world.World;

public class MushroomPlantBlock extends PlantBlock {
	protected MushroomPlantBlock(int i, int j) {
		super(i, j);
		float f = 0.2F;
		this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, f * 2.0F, 0.5F + f);
		this.setTickRandomly(true);
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (random.nextInt(100) == 0) {
			int i = x + random.nextInt(3) - 1;
			int j = y + random.nextInt(2) - random.nextInt(2);
			int k = z + random.nextInt(3) - 1;
			if (world.isAir(i, j, k) && this.canGrow(world, i, j, k)) {
				x += random.nextInt(3) - 1;
				z += random.nextInt(3) - 1;
				if (world.isAir(i, j, k) && this.canGrow(world, i, j, k)) {
					world.setBlock(i, j, k, this.id);
				}
			}
		}
	}

	@Override
	protected boolean canPlantOnTop(int id) {
		return Block.BLOCKS_OPAQUE[id];
	}

	@Override
	public boolean canGrow(World world, int x, int y, int z) {
		return y >= 0 && y < 128 ? world.getBrightness(x, y, z) < 13 && this.canPlantOnTop(world.getBlockId(x, y - 1, z)) : false;
	}
}
