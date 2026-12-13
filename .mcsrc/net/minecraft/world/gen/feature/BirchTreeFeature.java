package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;

public class BirchTreeFeature extends Feature {
	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		int i = random.nextInt(3) + 5;
		int j = 1;
		if (y >= 1 && y + i + 1 <= 128) {
			for (int k = y; k <= y + 1 + i; k++) {
				int l = 1;
				if (k == y) {
					l = 0;
				}

				if (k >= y + 1 + i - 2) {
					l = 2;
				}

				for (int n = x - l; n <= x + l && j != 0; n++) {
					for (int q = z - l; q <= z + l && j != 0; q++) {
						if (k >= 0 && k < 128) {
							int s = world.getBlockId(n, k, q);
							if (s != 0 && s != Block.LEAVES.id) {
								j = 0;
							}
						} else {
							j = 0;
						}
					}
				}
			}

			if (j == 0) {
				return false;
			}

			int var16 = world.getBlockId(x, y - 1, z);
			if ((var16 == Block.GRASS_BLOCK.id || var16 == Block.DIRT.id) && y < 128 - i - 1) {
				world.setBlockWithoutNotifyingNeighbors(x, y - 1, z, Block.DIRT.id);

				for (int m = y - 3 + i; m <= y + i; m++) {
					int o = m - (y + i);
					int r = 1 - o / 2;

					for (int t = x - r; t <= x + r; t++) {
						int u = t - x;

						for (int v = z - r; v <= z + r; v++) {
							int w = v - z;
							if ((Math.abs(u) != r || Math.abs(w) != r || random.nextInt(2) != 0 && o != 0) && !Block.BLOCKS_OPAQUE[world.getBlockId(t, m, v)]) {
								world.setBlockWithoutNotifyingNeighbors(t, m, v, Block.LEAVES.id, 2);
							}
						}
					}
				}

				for (int var18 = 0; var18 < i; var18++) {
					int p = world.getBlockId(x, y + var18, z);
					if (p == 0 || p == Block.LEAVES.id) {
						world.setBlockWithoutNotifyingNeighbors(x, y + var18, z, Block.LOG.id, 2);
					}
				}

				return true;
			} else {
				return false;
			}
		} else {
			return false;
		}
	}
}
