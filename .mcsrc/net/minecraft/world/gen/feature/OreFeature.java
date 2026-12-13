package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class OreFeature extends Feature {
	private int oreBlockId;
	private int oreCount;

	public OreFeature(int oreBlockId, int oreCount) {
		this.oreBlockId = oreBlockId;
		this.oreCount = oreCount;
	}

	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		float f6 = random.nextFloat() * (float) Math.PI;
		double d = x + 8 + MathHelper.sin(f6) * this.oreCount / 8.0F;
		double e = x + 8 - MathHelper.sin(f6) * this.oreCount / 8.0F;
		double f9 = z + 8 + MathHelper.cos(f6) * this.oreCount / 8.0F;
		double g = z + 8 - MathHelper.cos(f6) * this.oreCount / 8.0F;
		double h = y + random.nextInt(3) + 2;
		double i12 = y + random.nextInt(3) + 2;

		for (int i13 = 0; i13 <= this.oreCount; i13++) {
			double j14 = d + (e - d) * i13 / this.oreCount;
			double k15 = h + (i12 - h) * i13 / this.oreCount;
			double l16 = f9 + (g - f9) * i13 / this.oreCount;
			double m17 = random.nextDouble() * this.oreCount / 16.0;
			double n18 = (MathHelper.sin(i13 * (float) Math.PI / this.oreCount) + 1.0F) * m17 + 1.0;
			double o19 = (MathHelper.sin(i13 * (float) Math.PI / this.oreCount) + 1.0F) * m17 + 1.0;
			int j20 = MathHelper.floor(j14 - n18 / 2.0);
			int k21 = MathHelper.floor(k15 - o19 / 2.0);
			int l22 = MathHelper.floor(l16 - n18 / 2.0);
			int m23 = MathHelper.floor(j14 + n18 / 2.0);
			int n24 = MathHelper.floor(k15 + o19 / 2.0);
			int o25 = MathHelper.floor(l16 + n18 / 2.0);

			for (int p26 = j20; p26 <= m23; p26++) {
				double p27 = (p26 + 0.5 - j14) / (n18 / 2.0);
				if (p27 * p27 < 1.0) {
					for (int q28 = k21; q28 <= n24; q28++) {
						double q29 = (q28 + 0.5 - k15) / (o19 / 2.0);
						if (p27 * p27 + q29 * q29 < 1.0) {
							for (int r30 = l22; r30 <= o25; r30++) {
								double r31 = (r30 + 0.5 - l16) / (n18 / 2.0);
								if (p27 * p27 + q29 * q29 + r31 * r31 < 1.0 && world.getBlockId(p26, q28, r30) == Block.STONE.id) {
									world.setBlockWithoutNotifyingNeighbors(p26, q28, r30, this.oreBlockId);
								}
							}
						}
					}
				}
			}
		}

		return true;
	}
}
