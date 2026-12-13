package net.minecraft.world.gen.chunk;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.SandBlock;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.util.math.noise.OctavePerlinNoiseSampler;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.gen.carver.Carver;
import net.minecraft.world.gen.carver.NetherCaveCarver;
import net.minecraft.world.gen.feature.GlowstoneClusterFeature;
import net.minecraft.world.gen.feature.GlowstoneClusterRareFeature;
import net.minecraft.world.gen.feature.NetherFirePatchFeature;
import net.minecraft.world.gen.feature.NetherLavaSpringFeature;
import net.minecraft.world.gen.feature.PlantPatchFeature;

public class NetherChunkGenerator implements ChunkSource {
	private Random random;
	private OctavePerlinNoiseSampler minLimitPerlinNoise;
	private OctavePerlinNoiseSampler maxLimitPerlinNoise;
	private OctavePerlinNoiseSampler perlinNoise1;
	private OctavePerlinNoiseSampler perlinNoise2;
	private OctavePerlinNoiseSampler perlinNoise3;
	public OctavePerlinNoiseSampler scaleNoise;
	public OctavePerlinNoiseSampler depthNoise;
	private World world;
	private double[] heightMap;
	private double[] sandBuffer = new double[256];
	private double[] gravelBuffer = new double[256];
	private double[] depthBuffer = new double[256];
	private Carver cave = new NetherCaveCarver();
	double[] perlinNoiseBuffer;
	double[] minLimitPerlinNoiseBuffer;
	double[] maxLimitPerlinNoiseBuffer;
	double[] scaleNoiseBuffer;
	double[] depthNoiseBuffer;

	public NetherChunkGenerator(World world, long seed) {
		this.world = world;
		this.random = new Random(seed);
		this.minLimitPerlinNoise = new OctavePerlinNoiseSampler(this.random, 16);
		this.maxLimitPerlinNoise = new OctavePerlinNoiseSampler(this.random, 16);
		this.perlinNoise1 = new OctavePerlinNoiseSampler(this.random, 8);
		this.perlinNoise2 = new OctavePerlinNoiseSampler(this.random, 4);
		this.perlinNoise3 = new OctavePerlinNoiseSampler(this.random, 4);
		this.scaleNoise = new OctavePerlinNoiseSampler(this.random, 10);
		this.depthNoise = new OctavePerlinNoiseSampler(this.random, 16);
	}

	public void buildTerrain(int chunkX, int chunkZ, byte[] blocks) {
		int i4 = 4;
		int j5 = 32;
		int k6 = i4 + 1;
		int l7 = 17;
		int m8 = i4 + 1;
		this.heightMap = this.generateHeightMap(this.heightMap, chunkX * i4, 0, chunkZ * i4, k6, l7, m8);

		for (int n9 = 0; n9 < i4; n9++) {
			for (int o10 = 0; o10 < i4; o10++) {
				for (int p11 = 0; p11 < 16; p11++) {
					double d = 0.125;
					double e = this.heightMap[((n9 + 0) * m8 + o10 + 0) * l7 + p11 + 0];
					double f = this.heightMap[((n9 + 0) * m8 + o10 + 1) * l7 + p11 + 0];
					double g = this.heightMap[((n9 + 1) * m8 + o10 + 0) * l7 + p11 + 0];
					double h = this.heightMap[((n9 + 1) * m8 + o10 + 1) * l7 + p11 + 0];
					double i17 = (this.heightMap[((n9 + 0) * m8 + o10 + 0) * l7 + p11 + 1] - e) * d;
					double j18 = (this.heightMap[((n9 + 0) * m8 + o10 + 1) * l7 + p11 + 1] - f) * d;
					double k19 = (this.heightMap[((n9 + 1) * m8 + o10 + 0) * l7 + p11 + 1] - g) * d;
					double l20 = (this.heightMap[((n9 + 1) * m8 + o10 + 1) * l7 + p11 + 1] - h) * d;

					for (int q21 = 0; q21 < 8; q21++) {
						double m22 = 0.25;
						double n23 = e;
						double o24 = f;
						double p25 = (g - e) * m22;
						double q26 = (h - f) * m22;

						for (int r27 = 0; r27 < 4; r27++) {
							int s28 = r27 + n9 * 4 << 11 | 0 + o10 * 4 << 7 | p11 * 8 + q21;
							int t29 = 128;
							double r30 = 0.25;
							double s31 = n23;
							double t32 = (o24 - n23) * r30;

							for (int u = 0; u < 4; u++) {
								int v = 0;
								if (p11 * 8 + q21 < j5) {
									v = Block.LAVA.id;
								}

								if (s31 > 0.0) {
									v = Block.NETHERRACK.id;
								}

								blocks[s28] = (byte)v;
								s28 += t29;
								s31 += t32;
							}

							n23 += p25;
							o24 += q26;
						}

						e += i17;
						f += j18;
						g += k19;
						h += l20;
					}
				}
			}
		}
	}

	public void buildSurfaces(int chunkX, int chunkY, byte[] blocks) {
		int i = 64;
		double d = 0.03125;
		this.sandBuffer = this.perlinNoise2.create(this.sandBuffer, chunkX * 16, chunkY * 16, 0.0, 16, 16, 1, d, d, 1.0);
		this.gravelBuffer = this.perlinNoise2.create(this.gravelBuffer, chunkX * 16, 109.0134, chunkY * 16, 16, 1, 16, d, 1.0, d);
		this.depthBuffer = this.perlinNoise3.create(this.depthBuffer, chunkX * 16, chunkY * 16, 0.0, 16, 16, 1, d * 2.0, d * 2.0, d * 2.0);

		for (int j = 0; j < 16; j++) {
			for (int k = 0; k < 16; k++) {
				int l = this.sandBuffer[j + k * 16] + this.random.nextDouble() * 0.2 > 0.0 ? 1 : 0;
				int m = this.gravelBuffer[j + k * 16] + this.random.nextDouble() * 0.2 > 0.0 ? 1 : 0;
				int n = (int)(this.depthBuffer[j + k * 16] / 3.0 + 3.0 + this.random.nextDouble() * 0.25);
				int o = -1;
				int p = (byte)Block.NETHERRACK.id;
				int q = (byte)Block.NETHERRACK.id;

				for (int r = 127; r >= 0; r--) {
					int s = (k * 16 + j) * 128 + r;
					if (r >= 127 - this.random.nextInt(5)) {
						blocks[s] = (byte)Block.BEDROCK.id;
					} else if (r <= 0 + this.random.nextInt(5)) {
						blocks[s] = (byte)Block.BEDROCK.id;
					} else {
						int t = blocks[s];
						if (t == 0) {
							o = -1;
						} else if (t == Block.NETHERRACK.id) {
							if (o == -1) {
								if (n <= 0) {
									p = 0;
									q = (byte)Block.NETHERRACK.id;
								} else if (r >= i - 4 && r <= i + 1) {
									p = (byte)Block.NETHERRACK.id;
									q = (byte)Block.NETHERRACK.id;
									if (m != 0) {
										p = (byte)Block.GRAVEL.id;
									}

									if (m != 0) {
										q = (byte)Block.NETHERRACK.id;
									}

									if (l != 0) {
										p = (byte)Block.SOUL_SAND.id;
									}

									if (l != 0) {
										q = (byte)Block.SOUL_SAND.id;
									}
								}

								if (r < i && p == 0) {
									p = (byte)Block.LAVA.id;
								}

								o = n;
								if (r >= i - 1) {
									blocks[s] = (byte)p;
								} else {
									blocks[s] = (byte)q;
								}
							} else if (o > 0) {
								o--;
								blocks[s] = (byte)q;
							}
						}
					}
				}
			}
		}
	}

	@Override
	public Chunk loadChunk(int chunkX, int chunkZ) {
		return this.getChunk(chunkX, chunkZ);
	}

	@Override
	public Chunk getChunk(int chunkX, int chunkZ) {
		this.random.setSeed(chunkX * 341873128712L + chunkZ * 132897987541L);
		byte[] bs = new byte[32768];
		this.buildTerrain(chunkX, chunkZ, bs);
		this.buildSurfaces(chunkX, chunkZ, bs);
		this.cave.carve(this, this.world, chunkX, chunkZ, bs);
		return new Chunk(this.world, bs, chunkX, chunkZ);
	}

	private double[] generateHeightMap(double[] heightMap, int x, int y, int z, int sizeX, int sizeY, int sizeZ) {
		if (heightMap == null) {
			heightMap = new double[sizeX * sizeY * sizeZ];
		}

		double d = 684.412;
		double e = 2053.236;
		this.scaleNoiseBuffer = this.scaleNoise.create(this.scaleNoiseBuffer, x, y, z, sizeX, 1, sizeZ, 1.0, 0.0, 1.0);
		this.depthNoiseBuffer = this.depthNoise.create(this.depthNoiseBuffer, x, y, z, sizeX, 1, sizeZ, 100.0, 0.0, 100.0);
		this.perlinNoiseBuffer = this.perlinNoise1.create(this.perlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d / 80.0, e / 60.0, d / 80.0);
		this.minLimitPerlinNoiseBuffer = this.minLimitPerlinNoise.create(this.minLimitPerlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d, e, d);
		this.maxLimitPerlinNoiseBuffer = this.maxLimitPerlinNoise.create(this.maxLimitPerlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d, e, d);
		int i10 = 0;
		int j11 = 0;
		double[] ds = new double[sizeY];

		for (int k13 = 0; k13 < sizeY; k13++) {
			ds[k13] = Math.cos(k13 * Math.PI * 6.0 / sizeY) * 2.0;
			double f = k13;
			if (k13 > sizeY / 2) {
				f = sizeY - 1 - k13;
			}

			if (f < 4.0) {
				f = 4.0 - f;
				ds[k13] -= f * f * f * 10.0;
			}
		}

		for (int var36 = 0; var36 < sizeX; var36++) {
			for (int l15 = 0; l15 < sizeZ; l15++) {
				double g = (this.scaleNoiseBuffer[j11] + 256.0) / 512.0;
				if (g > 1.0) {
					g = 1.0;
				}

				double h = 0.0;
				double i18 = this.depthNoiseBuffer[j11] / 8000.0;
				if (i18 < 0.0) {
					i18 = -i18;
				}

				i18 = i18 * 3.0 - 3.0;
				if (i18 < 0.0) {
					i18 /= 2.0;
					if (i18 < -1.0) {
						i18 = -1.0;
					}

					i18 /= 1.4;
					i18 /= 2.0;
					g = 0.0;
				} else {
					if (i18 > 1.0) {
						i18 = 1.0;
					}

					i18 /= 6.0;
				}

				g += 0.5;
				i18 = i18 * sizeY / 16.0;
				j11++;

				for (int m19 = 0; m19 < sizeY; m19++) {
					double j20 = 0.0;
					double k21 = ds[m19];
					double l22 = this.minLimitPerlinNoiseBuffer[i10] / 512.0;
					double m23 = this.maxLimitPerlinNoiseBuffer[i10] / 512.0;
					double n = (this.perlinNoiseBuffer[i10] / 10.0 + 1.0) / 2.0;
					if (n < 0.0) {
						j20 = l22;
					} else if (n > 1.0) {
						j20 = m23;
					} else {
						j20 = l22 + (m23 - l22) * n;
					}

					j20 -= k21;
					if (m19 > sizeY - 4) {
						double o = (m19 - (sizeY - 4)) / 3.0F;
						j20 = j20 * (1.0 - o) + -10.0 * o;
					}

					if (m19 < h) {
						double p = (h - m19) / 4.0;
						if (p < 0.0) {
							p = 0.0;
						}

						if (p > 1.0) {
							p = 1.0;
						}

						j20 = j20 * (1.0 - p) + -10.0 * p;
					}

					heightMap[i10] = j20;
					i10++;
				}
			}
		}

		return heightMap;
	}

	@Override
	public boolean isChunkLoaded(int x, int z) {
		return true;
	}

	@Override
	public void decorate(ChunkSource source, int x, int z) {
		SandBlock.fallInstantly = true;
		int i = x * 16;
		int j = z * 16;

		for (int k = 0; k < 8; k++) {
			int l = i + this.random.nextInt(16) + 8;
			int n = this.random.nextInt(120) + 4;
			int t = j + this.random.nextInt(16) + 8;
			new NetherLavaSpringFeature(Block.FLOWING_LAVA.id).generate(this.world, this.random, l, n, t);
		}

		int var11 = this.random.nextInt(this.random.nextInt(10) + 1) + 1;

		for (int m = 0; m < var11; m++) {
			int o = i + this.random.nextInt(16) + 8;
			int u = this.random.nextInt(120) + 4;
			int z21 = j + this.random.nextInt(16) + 8;
			new NetherFirePatchFeature().generate(this.world, this.random, o, u, z21);
		}

		var11 = this.random.nextInt(this.random.nextInt(10) + 1);

		for (int var14 = 0; var14 < var11; var14++) {
			int p = i + this.random.nextInt(16) + 8;
			int v = this.random.nextInt(120) + 4;
			int a = j + this.random.nextInt(16) + 8;
			new GlowstoneClusterFeature().generate(this.world, this.random, p, v, a);
		}

		for (int var15 = 0; var15 < 10; var15++) {
			int q = i + this.random.nextInt(16) + 8;
			int w = this.random.nextInt(128);
			int b = j + this.random.nextInt(16) + 8;
			new GlowstoneClusterRareFeature().generate(this.world, this.random, q, w, b);
		}

		if (this.random.nextInt(1) == 0) {
			int var16 = i + this.random.nextInt(16) + 8;
			int r = this.random.nextInt(128);
			int x19 = j + this.random.nextInt(16) + 8;
			new PlantPatchFeature(Block.BROWN_MUSHROOM.id).generate(this.world, this.random, var16, r, x19);
		}

		if (this.random.nextInt(1) == 0) {
			int var17 = i + this.random.nextInt(16) + 8;
			int s = this.random.nextInt(128);
			int y = j + this.random.nextInt(16) + 8;
			new PlantPatchFeature(Block.RED_MUSHROOM.id).generate(this.world, this.random, var17, s, y);
		}

		SandBlock.fallInstantly = false;
	}

	@Override
	public boolean save(boolean saveEntities, LoadingDisplay display) {
		return true;
	}

	@Override
	public boolean tick() {
		return false;
	}

	@Override
	public boolean canSave() {
		return true;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public String getDebugInfo() {
		return "HellRandomLevelSource";
	}
}
