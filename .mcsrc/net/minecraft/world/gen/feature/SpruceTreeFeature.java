package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;

public class SpruceTreeFeature extends Feature {
	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		int i = random.nextInt(4) + 6;
		int j = 1 + random.nextInt(2);
		int k = i - j;
		int l = 2 + random.nextInt(2);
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
							int u = world.getBlockId(q, n, s);
							if (u != 0 && u != Block.LEAVES.id) {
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

			int var21 = world.getBlockId(x, y - 1, z);
			if ((var21 == Block.GRASS_BLOCK.id || var21 == Block.DIRT.id) && y < 128 - i - 1) {
				world.setBlockWithoutNotifyingNeighbors(x, y - 1, z, Block.DIRT.id);
				int p = random.nextInt(2);
				int r = 1;
				int t = 0;

				for (int v = 0; v <= k; v++) {
					int w = y + i - v;

					for (int y22 = x - p; y22 <= x + p; y22++) {
						int a = y22 - x;

						for (int b = z - p; b <= z + p; b++) {
							int c = b - z;
							if ((Math.abs(a) != p || Math.abs(c) != p || p <= 0) && !Block.BLOCKS_OPAQUE[world.getBlockId(y22, w, b)]) {
								world.setBlockWithoutNotifyingNeighbors(y22, w, b, Block.LEAVES.id, 1);
							}
						}
					}

					if (p >= r) {
						p = t;
						t = 1;
						if (++r > l) {
							r = l;
						}
					} else {
						p++;
					}
				}

				int var27 = random.nextInt(3);

				for (int x21 = 0; x21 < i - var27; x21++) {
					int z23 = world.getBlockId(x, y + x21, z);
					if (z23 == 0 || z23 == Block.LEAVES.id) {
						world.setBlockWithoutNotifyingNeighbors(x, y + x21, z, Block.LOG.id, 1);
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
