package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;

public class GlowstoneClusterRareFeature extends Feature {
	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		if (!world.isAir(x, y, z)) {
			return false;
		}

		if (world.getBlockId(x, y + 1, z) != Block.NETHERRACK.id) {
			return false;
		}

		world.setBlock(x, y, z, Block.GLOWSTONE.id);

		for (int i = 0; i < 1500; i++) {
			int j = x + random.nextInt(8) - random.nextInt(8);
			int k = y - random.nextInt(12);
			int l = z + random.nextInt(8) - random.nextInt(8);
			if (world.getBlockId(j, k, l) == 0) {
				int m = 0;

				for (int n = 0; n < 6; n++) {
					int o = 0;
					if (n == 0) {
						o = world.getBlockId(j - 1, k, l);
					}

					if (n == 1) {
						o = world.getBlockId(j + 1, k, l);
					}

					if (n == 2) {
						o = world.getBlockId(j, k - 1, l);
					}

					if (n == 3) {
						o = world.getBlockId(j, k + 1, l);
					}

					if (n == 4) {
						o = world.getBlockId(j, k, l - 1);
					}

					if (n == 5) {
						o = world.getBlockId(j, k, l + 1);
					}

					if (o == Block.GLOWSTONE.id) {
						m++;
					}
				}

				if (m == 1) {
					world.setBlock(j, k, l, Block.GLOWSTONE.id);
				}
			}
		}

		return true;
	}
}
