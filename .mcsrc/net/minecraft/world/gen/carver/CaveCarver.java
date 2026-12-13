package net.minecraft.world.gen.carver;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class CaveCarver extends Carver {
	protected void carve(int chunkX, int chunkZ, byte[] blocks, double x, double y, double z) {
		this.carveTunnels(chunkX, chunkZ, blocks, x, y, z, 1.0F + this.random.nextFloat() * 6.0F, 0.0F, 0.0F, -1, -1, 0.5);
	}

	protected void carveTunnels(
		int chunkX,
		int chunkZ,
		byte[] blocks,
		double x,
		double y,
		double z,
		float baseWidth,
		float yaw,
		float pitch,
		int tunnel,
		int tunnelCount,
		double widthHeightRatio
	) {
		double d = chunkX * 16 + 8;
		double e = chunkZ * 16 + 8;
		float f15 = 0.0F;
		float g16 = 0.0F;
		Random random = new Random(this.random.nextLong());
		if (tunnelCount <= 0) {
			int i18 = this.range * 16 - 16;
			tunnelCount = i18 - random.nextInt(i18 / 4);
		}

		int j19 = 0;
		if (tunnel == -1) {
			tunnel = tunnelCount / 2;
			j19 = 1;
		}

		int k20 = random.nextInt(tunnelCount / 2) + tunnelCount / 4;
		int l21 = random.nextInt(6) == 0 ? 1 : 0;

		while (tunnel < tunnelCount) {
			double f22 = 1.5 + MathHelper.sin(tunnel * (float) Math.PI / tunnelCount) * baseWidth * 1.0F;
			double g23 = f22 * widthHeightRatio;
			float h24 = MathHelper.cos(pitch);
			float i25 = MathHelper.sin(pitch);
			x += MathHelper.cos(yaw) * h24;
			y += i25;
			z += MathHelper.sin(yaw) * h24;
			if (l21 != 0) {
				pitch *= 0.92F;
			} else {
				pitch *= 0.7F;
			}

			pitch += g16 * 0.1F;
			yaw += f15 * 0.1F;
			g16 *= 0.9F;
			f15 *= 0.75F;
			g16 += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
			f15 += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
			if (j19 == 0 && tunnel == k20 && baseWidth > 1.0F) {
				this.carveTunnels(chunkX, chunkZ, blocks, x, y, z, random.nextFloat() * 0.5F + 0.5F, yaw - (float) (Math.PI / 2), pitch / 3.0F, tunnel, tunnelCount, 1.0);
				this.carveTunnels(chunkX, chunkZ, blocks, x, y, z, random.nextFloat() * 0.5F + 0.5F, yaw + (float) (Math.PI / 2), pitch / 3.0F, tunnel, tunnelCount, 1.0);
				return;
			}

			if (j19 != 0 || random.nextInt(4) != 0) {
				double h26 = x - d;
				double i29 = z - e;
				double j32 = tunnelCount - tunnel;
				double k35 = baseWidth + 2.0F + 16.0F;
				if (h26 * h26 + i29 * i29 - j32 * j32 > k35 * k35) {
					return;
				}

				if (!(x < d - 16.0 - f22 * 2.0) && !(z < e - 16.0 - f22 * 2.0) && !(x > d + 16.0 + f22 * 2.0) && !(z > e + 16.0 + f22 * 2.0)) {
					int m27 = MathHelper.floor(x - f22) - chunkX * 16 - 1;
					int n28 = MathHelper.floor(x + f22) - chunkX * 16 + 1;
					int o = MathHelper.floor(y - g23) - 1;
					int p = MathHelper.floor(y + g23) + 1;
					int q = MathHelper.floor(z - f22) - chunkZ * 16 - 1;
					int r = MathHelper.floor(z + f22) - chunkZ * 16 + 1;
					if (m27 < 0) {
						m27 = 0;
					}

					if (n28 > 16) {
						n28 = 16;
					}

					if (o < 1) {
						o = 1;
					}

					if (p > 120) {
						p = 120;
					}

					if (q < 0) {
						q = 0;
					}

					if (r > 16) {
						r = 16;
					}

					int s = 0;

					for (int t = m27; s == 0 && t < n28; t++) {
						for (int u = q; s == 0 && u < r; u++) {
							for (int v = p + 1; s == 0 && v >= o - 1; v--) {
								int w = (t * 16 + u) * 128 + v;
								if (v >= 0 && v < 128) {
									if (blocks[w] == Block.FLOWING_WATER.id || blocks[w] == Block.WATER.id) {
										s = 1;
									}

									if (v != o - 1 && t != m27 && t != n28 - 1 && u != q && u != r - 1) {
										v = o;
									}
								}
							}
						}
					}

					if (s == 0) {
						for (int var60 = m27; var60 < n28; var60++) {
							double l39 = (var60 + chunkX * 16 + 0.5 - x) / f22;

							for (int x42 = q; x42 < r; x42++) {
								double m43 = (x42 + chunkZ * 16 + 0.5 - z) / f22;
								int y44 = (var60 * 16 + x42) * 128 + p;
								int z45 = 0;
								if (l39 * l39 + m43 * m43 < 1.0) {
									for (int a = p - 1; a >= o; a--) {
										double n47 = (a + 0.5 - y) / g23;
										if (n47 > -0.7 && l39 * l39 + n47 * n47 + m43 * m43 < 1.0) {
											int b = blocks[y44];
											if (b == Block.GRASS_BLOCK.id) {
												z45 = 1;
											}

											if (b == Block.STONE.id || b == Block.DIRT.id || b == Block.GRASS_BLOCK.id) {
												if (a < 10) {
													blocks[y44] = (byte)Block.FLOWING_LAVA.id;
												} else {
													blocks[y44] = 0;
													if (z45 != 0 && blocks[y44 - 1] == Block.DIRT.id) {
														blocks[y44 - 1] = (byte)Block.GRASS_BLOCK.id;
													}
												}
											}
										}

										y44--;
									}
								}
							}
						}

						if (j19 != 0) {
							break;
						}
					}
				}
			}

			tunnel++;
		}
	}

	@Override
	protected void carve(World world, int startChunkX, int startChunkZ, int chunkX, int chunkZ, byte[] blocks) {
		int i = this.random.nextInt(this.random.nextInt(this.random.nextInt(40) + 1) + 1);
		if (this.random.nextInt(15) != 0) {
			i = 0;
		}

		for (int j = 0; j < i; j++) {
			double d = startChunkX * 16 + this.random.nextInt(16);
			double e = this.random.nextInt(this.random.nextInt(120) + 8);
			double f11 = startChunkZ * 16 + this.random.nextInt(16);
			int k = 1;
			if (this.random.nextInt(4) == 0) {
				this.carve(chunkX, chunkZ, blocks, d, e, f11);
				k += this.random.nextInt(4);
			}

			for (int l = 0; l < k; l++) {
				float f14 = this.random.nextFloat() * (float) Math.PI * 2.0F;
				float g = (this.random.nextFloat() - 0.5F) * 2.0F / 8.0F;
				float h = this.random.nextFloat() * 2.0F + this.random.nextFloat();
				this.carveTunnels(chunkX, chunkZ, blocks, d, e, f11, h, f14, g, 0, 0, 1.0);
			}
		}
	}
}
