package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class ClayOreFeature extends Feature {
	private int clayBlockId = Block.CLAY.id;
	private int blockCount;

	public ClayOreFeature(int blockCount) {
		this.blockCount = blockCount;
	}

	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		if (world.getMaterial(x, y, z) != Material.WATER) {
			return false;
		}

		float f6 = random.nextFloat() * (float) Math.PI;
		double d = x + 8 + MathHelper.sin(f6) * this.blockCount / 8.0F;
		double e = x + 8 - MathHelper.sin(f6) * this.blockCount / 8.0F;
		double f9 = z + 8 + MathHelper.cos(f6) * this.blockCount / 8.0F;
		double g = z + 8 - MathHelper.cos(f6) * this.blockCount / 8.0F;
		double h = y + random.nextInt(3) + 2;
		double i12 = y + random.nextInt(3) + 2;

		for (int i13 = 0; i13 <= this.blockCount; i13++) {
			double j14 = d + (e - d) * i13 / this.blockCount;
			double k15 = h + (i12 - h) * i13 / this.blockCount;
			double l16 = f9 + (g - f9) * i13 / this.blockCount;
			double m17 = random.nextDouble() * this.blockCount / 16.0;
			double n18 = (MathHelper.sin(i13 * (float) Math.PI / this.blockCount) + 1.0F) * m17 + 1.0;
			double o19 = (MathHelper.sin(i13 * (float) Math.PI / this.blockCount) + 1.0F) * m17 + 1.0;
			int j20 = MathHelper.floor(j14 - n18 / 2.0);
			int k21 = MathHelper.floor(j14 + n18 / 2.0);
			int l22 = MathHelper.floor(k15 - o19 / 2.0);
			int m23 = MathHelper.floor(k15 + o19 / 2.0);
			int n24 = MathHelper.floor(l16 - n18 / 2.0);
			int o25 = MathHelper.floor(l16 + n18 / 2.0);

			for (int p26 = j20; p26 <= k21; p26++) {
				for (int q27 = l22; q27 <= m23; q27++) {
					for (int r28 = n24; r28 <= o25; r28++) {
						double p29 = (p26 + 0.5 - j14) / (n18 / 2.0);
						double q30 = (q27 + 0.5 - k15) / (o19 / 2.0);
						double r31 = (r28 + 0.5 - l16) / (n18 / 2.0);
						if (p29 * p29 + q30 * q30 + r31 * r31 < 1.0) {
							int s = world.getBlockId(p26, q27, r28);
							if (s == Block.SAND.id) {
								world.setBlockWithoutNotifyingNeighbors(p26, q27, r28, this.clayBlockId);
							}
						}
					}
				}
			}
		}

		return true;
	}
}
