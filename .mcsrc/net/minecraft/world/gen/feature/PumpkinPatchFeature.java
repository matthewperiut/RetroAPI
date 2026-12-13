package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;

public class PumpkinPatchFeature extends Feature {
	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		for (int i = 0; i < 64; i++) {
			int j = x + random.nextInt(8) - random.nextInt(8);
			int k = y + random.nextInt(4) - random.nextInt(4);
			int l = z + random.nextInt(8) - random.nextInt(8);
			if (world.isAir(j, k, l) && world.getBlockId(j, k - 1, l) == Block.GRASS_BLOCK.id && Block.PUMPKIN.canPlaceAt(world, j, k, l)) {
				world.setBlockWithoutNotifyingNeighbors(j, k, l, Block.PUMPKIN.id, random.nextInt(4));
			}
		}

		return true;
	}
}
