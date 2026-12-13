package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;

public class PineTreeFeature extends Feature {
	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		int i = random.nextInt(5) + 7;
		int j = i - random.nextInt(2) - 3;
		int k = i - j;
		int l = 1 + random.nextInt(k + 1);
		int m = 1;
		if (y >= 1 && y + i + 1 <= 128) {
			for (int n = y; n <= y + 1 + i && m != 0; n++) {
				int o = 1;
				if (n - y < j) {
					o = 0;
				} else {
					o = l;
				}

				for (int q = x - o; q <= x + o && m != 0; q++) {
					for (int s = z - o; s <= z + o && m != 0; s++) {
						if (n >= 0 && n < 128) {
							int v = world.getBlockId(q, n, s);
							if (v != 0 && v != Block.LEAVES.id) {
								m = 0;
							}
						} else {
							m = 0;
						}
					}
				}
			}

			if (m == 0) {
				return false;
			}

			int var18 = world.getBlockId(x, y - 1, z);
			if ((var18 == Block.GRASS_BLOCK.id || var18 == Block.DIRT.id) && y < 128 - i - 1) {
				world.setBlockWithoutNotifyingNeighbors(x, y - 1, z, Block.DIRT.id);
				int p = 0;

				for (int r = y + i; r >= y + j; r--) {
					for (int t = x - p; t <= x + p; t++) {
						int w = t - x;

						for (int x21 = z - p; x21 <= z + p; x21++) {
							int y22 = x21 - z;
							if ((Math.abs(w) != p || Math.abs(y22) != p || p <= 0) && !Block.BLOCKS_OPAQUE[world.getBlockId(t, r, x21)]) {
								world.setBlockWithoutNotifyingNeighbors(t, r, x21, Block.LEAVES.id, 1);
							}
						}
					}

					if (p >= 1 && r == y + j + 1) {
						p--;
					} else if (p < l) {
						p++;
					}
				}

				for (int var22 = 0; var22 < i - 1; var22++) {
					int u = world.getBlockId(x, y + var22, z);
					if (u == 0 || u == Block.LEAVES.id) {
						world.setBlockWithoutNotifyingNeighbors(x, y + var22, z, Block.LOG.id, 1);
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
