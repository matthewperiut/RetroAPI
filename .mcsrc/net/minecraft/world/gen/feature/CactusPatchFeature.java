package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;

public class CactusPatchFeature extends Feature {
	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		for (int i = 0; i < 10; i++) {
			int j = x + random.nextInt(8) - random.nextInt(8);
			int k = y + random.nextInt(4) - random.nextInt(4);
			int l = z + random.nextInt(8) - random.nextInt(8);
			if (world.isAir(j, k, l)) {
				int m = 1 + random.nextInt(random.nextInt(3) + 1);

				for (int n = 0; n < m; n++) {
					if (Block.CACTUS.canGrow(world, j, k + n, l)) {
						world.setBlockWithoutNotifyingNeighbors(j, k + n, l, Block.CACTUS.id);
					}
				}
			}
		}

		return true;
	}
}
