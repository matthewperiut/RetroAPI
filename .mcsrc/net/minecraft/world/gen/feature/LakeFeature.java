package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

public class LakeFeature extends Feature {
	private int waterBlockId;

	public LakeFeature(int waterBlockId) {
		this.waterBlockId = waterBlockId;
	}

	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		x -= 8;
		z -= 8;

		while (y > 0 && world.isAir(x, y, z)) {
			y--;
		}

		y -= 4;
		boolean[] bls = new boolean[2048];
		int i7 = random.nextInt(4) + 4;

		for (int j8 = 0; j8 < i7; j8++) {
			double d = random.nextDouble() * 6.0 + 3.0;
			double e = random.nextDouble() * 4.0 + 2.0;
			double f = random.nextDouble() * 6.0 + 3.0;
			double g = random.nextDouble() * (16.0 - d - 2.0) + 1.0 + d / 2.0;
			double h = random.nextDouble() * (8.0 - e - 4.0) + 2.0 + e / 2.0;
			double i25 = random.nextDouble() * (16.0 - f - 2.0) + 1.0 + f / 2.0;

			for (int u = 1; u < 15; u++) {
				for (int v = 1; v < 15; v++) {
					for (int w = 1; w < 7; w++) {
						double j29 = (u - g) / (d / 2.0);
						double k30 = (w - h) / (e / 2.0);
						double l31 = (v - i25) / (f / 2.0);
						double m32 = j29 * j29 + k30 * k30 + l31 * l31;
						if (m32 < 1.0) {
							bls[(u * 16 + v) * 8 + w] = true;
						}
					}
				}
			}
		}

		for (int var35 = 0; var35 < 16; var35++) {
			for (int k10 = 0; k10 < 16; k10++) {
				for (int o = 0; o < 8; o++) {
					int s = bls[(var35 * 16 + k10) * 8 + o]
							|| (var35 >= 15 || !bls[((var35 + 1) * 16 + k10) * 8 + o])
								&& (var35 <= 0 || !bls[((var35 - 1) * 16 + k10) * 8 + o])
								&& (k10 >= 15 || !bls[(var35 * 16 + k10 + 1) * 8 + o])
								&& (k10 <= 0 || !bls[(var35 * 16 + (k10 - 1)) * 8 + o])
								&& (o >= 7 || !bls[(var35 * 16 + k10) * 8 + o + 1])
								&& (o <= 0 || !bls[(var35 * 16 + k10) * 8 + (o - 1)])
						? 0
						: 1;
					if (s != 0) {
						Material material = world.getMaterial(x + var35, y + o, z + k10);
						if (o >= 4 && material.isFluid()) {
							return false;
						}

						if (o < 4 && !material.isSolid() && world.getBlockId(x + var35, y + o, z + k10) != this.waterBlockId) {
							return false;
						}
					}
				}
			}
		}

		for (int var36 = 0; var36 < 16; var36++) {
			for (int l11 = 0; l11 < 16; l11++) {
				for (int p = 0; p < 8; p++) {
					if (bls[(var36 * 16 + l11) * 8 + p]) {
						world.setBlockWithoutNotifyingNeighbors(x + var36, y + p, z + l11, p >= 4 ? 0 : this.waterBlockId);
					}
				}
			}
		}

		for (int var37 = 0; var37 < 16; var37++) {
			for (int m12 = 0; m12 < 16; m12++) {
				for (int q = 4; q < 8; q++) {
					if (bls[(var37 * 16 + m12) * 8 + q]
						&& world.getBlockId(x + var37, y + q - 1, z + m12) == Block.DIRT.id
						&& world.getBrightness(LightType.SKY, x + var37, y + q, z + m12) > 0) {
						world.setBlockWithoutNotifyingNeighbors(x + var37, y + q - 1, z + m12, Block.GRASS_BLOCK.id);
					}
				}
			}
		}

		if (Block.BLOCKS[this.waterBlockId].material == Material.LAVA) {
			for (int var38 = 0; var38 < 16; var38++) {
				for (int n = 0; n < 16; n++) {
					for (int r = 0; r < 8; r++) {
						int t = bls[(var38 * 16 + n) * 8 + r]
								|| (var38 >= 15 || !bls[((var38 + 1) * 16 + n) * 8 + r])
									&& (var38 <= 0 || !bls[((var38 - 1) * 16 + n) * 8 + r])
									&& (n >= 15 || !bls[(var38 * 16 + n + 1) * 8 + r])
									&& (n <= 0 || !bls[(var38 * 16 + (n - 1)) * 8 + r])
									&& (r >= 7 || !bls[(var38 * 16 + n) * 8 + r + 1])
									&& (r <= 0 || !bls[(var38 * 16 + n) * 8 + (r - 1)])
							? 0
							: 1;
						if (t != 0 && (r < 4 || random.nextInt(2) != 0) && world.getMaterial(x + var38, y + r, z + n).isSolid()) {
							world.setBlockWithoutNotifyingNeighbors(x + var38, y + r, z + n, Block.STONE.id);
						}
					}
				}
			}
		}

		return true;
	}
}
