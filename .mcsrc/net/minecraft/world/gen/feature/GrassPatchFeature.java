package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.PlantBlock;
import net.minecraft.world.World;

public class GrassPatchFeature extends Feature {
	private int tallGrassBlockId;
	private int tallGrassBlockMeta;

	public GrassPatchFeature(int tallGrassBlockId, int tallGrassBlockMeta) {
		this.tallGrassBlockId = tallGrassBlockId;
		this.tallGrassBlockMeta = tallGrassBlockMeta;
	}

	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		int i = 0;

		while (((i = world.getBlockId(x, y, z)) == 0 || i == Block.LEAVES.id) && y > 0) {
			y--;
		}

		for (int j = 0; j < 128; j++) {
			int k = x + random.nextInt(8) - random.nextInt(8);
			int l = y + random.nextInt(4) - random.nextInt(4);
			int m = z + random.nextInt(8) - random.nextInt(8);
			if (world.isAir(k, l, m) && ((PlantBlock)Block.BLOCKS[this.tallGrassBlockId]).canGrow(world, k, l, m)) {
				world.setBlockWithoutNotifyingNeighbors(k, l, m, this.tallGrassBlockId, this.tallGrassBlockMeta);
			}
		}

		return true;
	}
}
