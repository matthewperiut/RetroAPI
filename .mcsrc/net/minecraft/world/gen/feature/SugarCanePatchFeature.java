package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;

public class SugarCanePatchFeature extends Feature {
	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		for (int i = 0; i < 20; i++) {
			int j = x + random.nextInt(4) - random.nextInt(4);
			int k = y;
			int l = z + random.nextInt(4) - random.nextInt(4);
			if (world.isAir(j, k, l)
				&& (
					world.getMaterial(j - 1, k - 1, l) == Material.WATER
						|| world.getMaterial(j + 1, k - 1, l) == Material.WATER
						|| world.getMaterial(j, k - 1, l - 1) == Material.WATER
						|| world.getMaterial(j, k - 1, l + 1) == Material.WATER
				)) {
				int m = 2 + random.nextInt(random.nextInt(3) + 1);

				for (int n = 0; n < m; n++) {
					if (Block.SUGAR_CANE.canGrow(world, j, k + n, l)) {
						world.setBlockWithoutNotifyingNeighbors(j, k + n, l, Block.SUGAR_CANE.id);
					}
				}
			}
		}

		return true;
	}
}
