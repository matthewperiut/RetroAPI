package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.PlantBlock;
import net.minecraft.world.World;

public class PlantPatchFeature extends Feature {
	private int plantBlockId;

	public PlantPatchFeature(int plantBlockId) {
		this.plantBlockId = plantBlockId;
	}

	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		for (int i = 0; i < 64; i++) {
			int j = x + random.nextInt(8) - random.nextInt(8);
			int k = y + random.nextInt(4) - random.nextInt(4);
			int l = z + random.nextInt(8) - random.nextInt(8);
			if (world.isAir(j, k, l) && ((PlantBlock)Block.BLOCKS[this.plantBlockId]).canGrow(world, j, k, l)) {
				world.setBlockWithoutNotifyingNeighbors(j, k, l, this.plantBlockId);
			}
		}

		return true;
	}
}
