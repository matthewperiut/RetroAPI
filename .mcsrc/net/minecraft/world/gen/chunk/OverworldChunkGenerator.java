package net.minecraft.world.gen.chunk;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.SandBlock;
import net.minecraft.block.material.Material;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.util.math.noise.OctavePerlinNoiseSampler;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.gen.carver.Carver;
import net.minecraft.world.gen.carver.CaveCarver;
import net.minecraft.world.gen.feature.CactusPatchFeature;
import net.minecraft.world.gen.feature.ClayOreFeature;
import net.minecraft.world.gen.feature.DeadBushPatchFeature;
import net.minecraft.world.gen.feature.DungeonFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.GrassPatchFeature;
import net.minecraft.world.gen.feature.LakeFeature;
import net.minecraft.world.gen.feature.OreFeature;
import net.minecraft.world.gen.feature.PlantPatchFeature;
import net.minecraft.world.gen.feature.PumpkinPatchFeature;
import net.minecraft.world.gen.feature.SpringFeature;
import net.minecraft.world.gen.feature.SugarCanePatchFeature;

public class OverworldChunkGenerator implements ChunkSource {
	private Random random;
	private OctavePerlinNoiseSampler minLimitPerlinNoise;
	private OctavePerlinNoiseSampler maxLimitPerlinNoise;
	private OctavePerlinNoiseSampler perlinNoise1;
	private OctavePerlinNoiseSampler perlinNoise2;
	private OctavePerlinNoiseSampler perlinNoise3;
	public OctavePerlinNoiseSampler floatingIslandScale;
	public OctavePerlinNoiseSampler floatingIslandNoise;
	public OctavePerlinNoiseSampler forestNoise;
	private World world;
	private double[] heightMap;
	private double[] sandBuffer = new double[256];
	private double[] gravelBuffer = new double[256];
	private double[] depthBuffer = new double[256];
	private Carver cave = new CaveCarver();
	private Biome[] biomes;
	double[] perlinNoiseBuffer;
	double[] minLimitPerlinNoiseBuffer;
	double[] maxLimitPerlinNoiseBuffer;
	double[] scaleNoiseBuffer;
	double[] depthNoiseBuffer;
	int[][] waterDepths = new int[32][32];
	private double[] temperatures;

	public OverworldChunkGenerator(World world, long seed) {
		this.world = world;
		this.random = new Random(seed);
		this.minLimitPerlinNoise = new OctavePerlinNoiseSampler(this.random, 16);
		this.maxLimitPerlinNoise = new OctavePerlinNoiseSampler(this.random, 16);
		this.perlinNoise1 = new OctavePerlinNoiseSampler(this.random, 8);
		this.perlinNoise2 = new OctavePerlinNoiseSampler(this.random, 4);
		this.perlinNoise3 = new OctavePerlinNoiseSampler(this.random, 4);
		this.floatingIslandScale = new OctavePerlinNoiseSampler(this.random, 10);
		this.floatingIslandNoise = new OctavePerlinNoiseSampler(this.random, 16);
		this.forestNoise = new OctavePerlinNoiseSampler(this.random, 8);
	}

	public void buildTerrain(int chunkX, int chunkZ, byte[] blocks, Biome[] biomes, double[] temperatures) {
		int i6 = 4;
		int j7 = 64;
		int k8 = i6 + 1;
		int l9 = 17;
		int m10 = i6 + 1;
		this.heightMap = this.generateHeightMap(this.heightMap, chunkX * i6, 0, chunkZ * i6, k8, l9, m10);

		for (int n11 = 0; n11 < i6; n11++) {
			for (int o12 = 0; o12 < i6; o12++) {
				for (int p13 = 0; p13 < 16; p13++) {
					double d = 0.125;
					double e = this.heightMap[((n11 + 0) * m10 + o12 + 0) * l9 + p13 + 0];
					double f = this.heightMap[((n11 + 0) * m10 + o12 + 1) * l9 + p13 + 0];
					double g = this.heightMap[((n11 + 1) * m10 + o12 + 0) * l9 + p13 + 0];
					double h = this.heightMap[((n11 + 1) * m10 + o12 + 1) * l9 + p13 + 0];
					double i19 = (this.heightMap[((n11 + 0) * m10 + o12 + 0) * l9 + p13 + 1] - e) * d;
					double j20 = (this.heightMap[((n11 + 0) * m10 + o12 + 1) * l9 + p13 + 1] - f) * d;
					double k21 = (this.heightMap[((n11 + 1) * m10 + o12 + 0) * l9 + p13 + 1] - g) * d;
					double l22 = (this.heightMap[((n11 + 1) * m10 + o12 + 1) * l9 + p13 + 1] - h) * d;

					for (int q23 = 0; q23 < 8; q23++) {
						double m24 = 0.25;
						double n25 = e;
						double o26 = f;
						double p27 = (g - e) * m24;
						double q28 = (h - f) * m24;

						for (int r29 = 0; r29 < 4; r29++) {
							int s30 = r29 + n11 * 4 << 11 | 0 + o12 * 4 << 7 | p13 * 8 + q23;
							int t31 = 128;
							double r32 = 0.25;
							double s33 = n25;
							double t34 = (o26 - n25) * r32;

							for (int u35 = 0; u35 < 4; u35++) {
								double u36 = temperatures[(n11 * 4 + r29) * 16 + o12 * 4 + u35];
								int v = 0;
								if (p13 * 8 + q23 < j7) {
									if (u36 < 0.5 && p13 * 8 + q23 >= j7 - 1) {
										v = Block.ICE.id;
									} else {
										v = Block.WATER.id;
									}
								}

								if (s33 > 0.0) {
									v = Block.STONE.id;
								}

								blocks[s30] = (byte)v;
								s30 += t31;
								s33 += t34;
							}

							n25 += p27;
							o26 += q28;
						}

						e += i19;
						f += j20;
						g += k21;
						h += l22;
					}
				}
			}
		}
	}

	public void buildSurfaces(int chunkX, int chunkZ, byte[] blocks, Biome[] biomes) {
		int i = 64;
		double d = 0.03125;
		this.sandBuffer = this.perlinNoise2.create(this.sandBuffer, chunkX * 16, chunkZ * 16, 0.0, 16, 16, 1, d, d, 1.0);
		this.gravelBuffer = this.perlinNoise2.create(this.gravelBuffer, chunkX * 16, 109.0134, chunkZ * 16, 16, 1, 16, d, 1.0, d);
		this.depthBuffer = this.perlinNoise3.create(this.depthBuffer, chunkX * 16, chunkZ * 16, 0.0, 16, 16, 1, d * 2.0, d * 2.0, d * 2.0);

		for (int j = 0; j < 16; j++) {
			for (int k = 0; k < 16; k++) {
				Biome biome = biomes[j + k * 16];
				int l = this.sandBuffer[j + k * 16] + this.random.nextDouble() * 0.2 > 0.0 ? 1 : 0;
				int m = this.gravelBuffer[j + k * 16] + this.random.nextDouble() * 0.2 > 3.0 ? 1 : 0;
				int n = (int)(this.depthBuffer[j + k * 16] / 3.0 + 3.0 + this.random.nextDouble() * 0.25);
				int o = -1;
				int p = biome.topBlockId;
				int q = biome.soilBlockId;

				for (int r = 127; r >= 0; r--) {
					int s = (k * 16 + j) * 128 + r;
					if (r <= 0 + this.random.nextInt(5)) {
						blocks[s] = (byte)Block.BEDROCK.id;
					} else {
						int t = blocks[s];
						if (t == 0) {
							o = -1;
						} else if (t == Block.STONE.id) {
							if (o == -1) {
								if (n <= 0) {
									p = 0;
									q = (byte)Block.STONE.id;
								} else if (r >= i - 4 && r <= i + 1) {
									p = biome.topBlockId;
									q = biome.soilBlockId;
									if (m != 0) {
										p = 0;
									}

									if (m != 0) {
										q = (byte)Block.GRAVEL.id;
									}

									if (l != 0) {
										p = (byte)Block.SAND.id;
									}

									if (l != 0) {
										q = (byte)Block.SAND.id;
									}
								}

								if (r < i && p == 0) {
									p = (byte)Block.WATER.id;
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
								if (o == 0 && q == Block.SAND.id) {
									o = this.random.nextInt(4);
									q = (byte)Block.SANDSTONE.id;
								}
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
		Chunk chunk = new Chunk(this.world, bs, chunkX, chunkZ);
		this.biomes = this.world.getBiomeSource().getBiomesInArea(this.biomes, chunkX * 16, chunkZ * 16, 16, 16);
		double[] ds = this.world.getBiomeSource().temperatureMap;
		this.buildTerrain(chunkX, chunkZ, bs, this.biomes, ds);
		this.buildSurfaces(chunkX, chunkZ, bs, this.biomes);
		this.cave.carve(this, this.world, chunkX, chunkZ, bs);
		chunk.populateHeightMap();
		return chunk;
	}

	private double[] generateHeightMap(double[] heightMap, int x, int y, int z, int sizeX, int sizeY, int sizeZ) {
		if (heightMap == null) {
			heightMap = new double[sizeX * sizeY * sizeZ];
		}

		double d = 684.412;
		double e = 684.412;
		double[] ds = this.world.getBiomeSource().temperatureMap;
		double[] es = this.world.getBiomeSource().downfallMap;
		this.scaleNoiseBuffer = this.floatingIslandScale.create(this.scaleNoiseBuffer, x, z, sizeX, sizeZ, 1.121, 1.121, 0.5);
		this.depthNoiseBuffer = this.floatingIslandNoise.create(this.depthNoiseBuffer, x, z, sizeX, sizeZ, 200.0, 200.0, 0.5);
		this.perlinNoiseBuffer = this.perlinNoise1.create(this.perlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d / 80.0, e / 160.0, d / 80.0);
		this.minLimitPerlinNoiseBuffer = this.minLimitPerlinNoise.create(this.minLimitPerlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d, e, d);
		this.maxLimitPerlinNoiseBuffer = this.maxLimitPerlinNoise.create(this.maxLimitPerlinNoiseBuffer, x, y, z, sizeX, sizeY, sizeZ, d, e, d);
		int i12 = 0;
		int j13 = 0;
		int k14 = 16 / sizeX;

		for (int l15 = 0; l15 < sizeX; l15++) {
			int m16 = l15 * k14 + k14 / 2;

			for (int n17 = 0; n17 < sizeZ; n17++) {
				int o18 = n17 * k14 + k14 / 2;
				double f = ds[m16 * 16 + o18];
				double g = es[m16 * 16 + o18] * f;
				double h = 1.0 - g;
				h *= h;
				h *= h;
				h = 1.0 - h;
				double i22 = (this.scaleNoiseBuffer[j13] + 256.0) / 512.0;
				i22 *= h;
				if (i22 > 1.0) {
					i22 = 1.0;
				}

				double j23 = this.depthNoiseBuffer[j13] / 8000.0;
				if (j23 < 0.0) {
					j23 = -j23 * 0.3;
				}

				j23 = j23 * 3.0 - 2.0;
				if (j23 < 0.0) {
					j23 /= 2.0;
					if (j23 < -1.0) {
						j23 = -1.0;
					}

					j23 /= 1.4;
					j23 /= 2.0;
					i22 = 0.0;
				} else {
					if (j23 > 1.0) {
						j23 = 1.0;
					}

					j23 /= 8.0;
				}

				if (i22 < 0.0) {
					i22 = 0.0;
				}

				i22 += 0.5;
				j23 = j23 * sizeY / 16.0;
				double k24 = sizeY / 2.0 + j23 * 4.0;
				j13++;

				for (int p25 = 0; p25 < sizeY; p25++) {
					double l26 = 0.0;
					double m27 = (p25 - k24) * 12.0 / i22;
					if (m27 < 0.0) {
						m27 *= 4.0;
					}

					double n28 = this.minLimitPerlinNoiseBuffer[i12] / 512.0;
					double o29 = this.maxLimitPerlinNoiseBuffer[i12] / 512.0;
					double p30 = (this.perlinNoiseBuffer[i12] / 10.0 + 1.0) / 2.0;
					if (p30 < 0.0) {
						l26 = n28;
					} else if (p30 > 1.0) {
						l26 = o29;
					} else {
						l26 = n28 + (o29 - n28) * p30;
					}

					l26 -= m27;
					if (p25 > sizeY - 4) {
						double q = (p25 - (sizeY - 4)) / 3.0F;
						l26 = l26 * (1.0 - q) + -10.0 * q;
					}

					heightMap[i12] = l26;
					i12++;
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
		Biome biome = this.world.getBiomeSource().getBiome(i + 16, j + 16);
		this.random.setSeed(this.world.getSeed());
		long l7 = this.random.nextLong() / 2L * 2L + 1L;
		long m8 = this.random.nextLong() / 2L * 2L + 1L;
		this.random.setSeed(x * l7 + z * m8 ^ this.world.getSeed());
		double d9 = 0.25;
		if (this.random.nextInt(4) == 0) {
			int k = i + this.random.nextInt(16) + 8;
			int n = this.random.nextInt(128);
			int a = j + this.random.nextInt(16) + 8;
			new LakeFeature(Block.WATER.id).generate(this.world, this.random, k, n, a);
		}

		if (this.random.nextInt(8) == 0) {
			int l11 = i + this.random.nextInt(16) + 8;
			int o = this.random.nextInt(this.random.nextInt(120) + 8);
			int b = j + this.random.nextInt(16) + 8;
			if (o < 64 || this.random.nextInt(10) == 0) {
				new LakeFeature(Block.LAVA.id).generate(this.world, this.random, l11, o, b);
			}
		}

		for (int m12 = 0; m12 < 8; m12++) {
			int p = i + this.random.nextInt(16) + 8;
			int c = this.random.nextInt(128);
			int in = j + this.random.nextInt(16) + 8;
			new DungeonFeature().generate(this.world, this.random, p, c, in);
		}

		for (int var28 = 0; var28 < 10; var28++) {
			int q = i + this.random.nextInt(16);
			int d29 = this.random.nextInt(128);
			int io = j + this.random.nextInt(16);
			new ClayOreFeature(32).generate(this.world, this.random, q, d29, io);
		}

		for (int var29 = 0; var29 < 20; var29++) {
			int r = i + this.random.nextInt(16);
			int e30 = this.random.nextInt(128);
			int ip = j + this.random.nextInt(16);
			new OreFeature(Block.DIRT.id, 32).generate(this.world, this.random, r, e30, ip);
		}

		for (int var30 = 0; var30 < 10; var30++) {
			int s = i + this.random.nextInt(16);
			int f = this.random.nextInt(128);
			int iq = j + this.random.nextInt(16);
			new OreFeature(Block.GRAVEL.id, 32).generate(this.world, this.random, s, f, iq);
		}

		for (int var31 = 0; var31 < 20; var31++) {
			int t = i + this.random.nextInt(16);
			int g = this.random.nextInt(128);
			int ir = j + this.random.nextInt(16);
			new OreFeature(Block.COAL_ORE.id, 16).generate(this.world, this.random, t, g, ir);
		}

		for (int var32 = 0; var32 < 20; var32++) {
			int u = i + this.random.nextInt(16);
			int h = this.random.nextInt(64);
			int is = j + this.random.nextInt(16);
			new OreFeature(Block.IRON_ORE.id, 8).generate(this.world, this.random, u, h, is);
		}

		for (int var33 = 0; var33 < 2; var33++) {
			int v = i + this.random.nextInt(16);
			int ii = this.random.nextInt(32);
			int it = j + this.random.nextInt(16);
			new OreFeature(Block.GOLD_ORE.id, 8).generate(this.world, this.random, v, ii, it);
		}

		for (int var34 = 0; var34 < 8; var34++) {
			int w = i + this.random.nextInt(16);
			int ij = this.random.nextInt(16);
			int iu = j + this.random.nextInt(16);
			new OreFeature(Block.REDSTONE_ORE.id, 7).generate(this.world, this.random, w, ij, iu);
		}

		for (int var35 = 0; var35 < 1; var35++) {
			int x23 = i + this.random.nextInt(16);
			int ik = this.random.nextInt(16);
			int iv = j + this.random.nextInt(16);
			new OreFeature(Block.DIAMOND_ORE.id, 7).generate(this.world, this.random, x23, ik, iv);
		}

		for (int var36 = 0; var36 < 1; var36++) {
			int y = i + this.random.nextInt(16);
			int il = this.random.nextInt(16) + this.random.nextInt(16);
			int iw = j + this.random.nextInt(16);
			new OreFeature(Block.LAPIS_ORE.id, 6).generate(this.world, this.random, y, il, iw);
		}

		d9 = 0.5;
		int var37 = (int)((this.forestNoise.sample(i * d9, j * d9) / 8.0 + this.random.nextDouble() * 4.0 + 4.0) / 3.0);
		int z25 = 0;
		if (this.random.nextInt(10) == 0) {
			z25++;
		}

		if (biome == Biome.FOREST) {
			z25 += var37 + 5;
		}

		if (biome == Biome.RAINFOREST) {
			z25 += var37 + 5;
		}

		if (biome == Biome.SEASONAL_FOREST) {
			z25 += var37 + 2;
		}

		if (biome == Biome.TAIGA) {
			z25 += var37 + 5;
		}

		if (biome == Biome.DESERT) {
			z25 -= 20;
		}

		if (biome == Biome.TUNDRA) {
			z25 -= 20;
		}

		if (biome == Biome.PLAINS) {
			z25 -= 20;
		}

		for (int im = 0; im < z25; im++) {
			int ix = i + this.random.nextInt(16) + 8;
			int iz = j + this.random.nextInt(16) + 8;
			Feature feature = biome.getRandomTreeFeature(this.random);
			feature.prepare(1.0, 1.0, 1.0);
			feature.generate(this.world, this.random, ix, this.world.getTopY(ix, iz), iz);
		}

		int var62 = 0;
		if (biome == Biome.FOREST) {
			var62 = 2;
		}

		if (biome == Biome.SEASONAL_FOREST) {
			var62 = 4;
		}

		if (biome == Biome.TAIGA) {
			var62 = 2;
		}

		if (biome == Biome.PLAINS) {
			var62 = 3;
		}

		for (int iy = 0; iy < var62; iy++) {
			int ia = i + this.random.nextInt(16) + 8;
			int ic = this.random.nextInt(128);
			int jl = j + this.random.nextInt(16) + 8;
			new PlantPatchFeature(Block.DANDELION.id).generate(this.world, this.random, ia, ic, jl);
		}

		int var74 = 0;
		if (biome == Biome.FOREST) {
			var74 = 2;
		}

		if (biome == Biome.RAINFOREST) {
			var74 = 10;
		}

		if (biome == Biome.SEASONAL_FOREST) {
			var74 = 2;
		}

		if (biome == Biome.TAIGA) {
			var74 = 1;
		}

		if (biome == Biome.PLAINS) {
			var74 = 10;
		}

		for (int ib = 0; ib < var74; ib++) {
			int id = 1;
			if (biome == Biome.RAINFOREST && this.random.nextInt(3) != 0) {
				id = 2;
			}

			int jm = i + this.random.nextInt(16) + 8;
			int jx = this.random.nextInt(128);
			int je = j + this.random.nextInt(16) + 8;
			new GrassPatchFeature(Block.GRASS.id, id).generate(this.world, this.random, jm, jx, je);
		}

		var74 = 0;
		if (biome == Biome.DESERT) {
			var74 = 2;
		}

		for (int var78 = 0; var78 < var74; var78++) {
			int ie = i + this.random.nextInt(16) + 8;
			int jn = this.random.nextInt(128);
			int jy = j + this.random.nextInt(16) + 8;
			new DeadBushPatchFeature(Block.DEAD_BUSH.id).generate(this.world, this.random, ie, jn, jy);
		}

		if (this.random.nextInt(2) == 0) {
			int var79 = i + this.random.nextInt(16) + 8;
			int if = this.random.nextInt(128);
			int jo = j + this.random.nextInt(16) + 8;
			new PlantPatchFeature(Block.ROSE.id).generate(this.world, this.random, var79, if, jo);
		}

		if (this.random.nextInt(4) == 0) {
			int var80 = i + this.random.nextInt(16) + 8;
			int ig = this.random.nextInt(128);
			int jp = j + this.random.nextInt(16) + 8;
			new PlantPatchFeature(Block.BROWN_MUSHROOM.id).generate(this.world, this.random, var80, ig, jp);
		}

		if (this.random.nextInt(8) == 0) {
			int var81 = i + this.random.nextInt(16) + 8;
			int ih = this.random.nextInt(128);
			int jq = j + this.random.nextInt(16) + 8;
			new PlantPatchFeature(Block.RED_MUSHROOM.id).generate(this.world, this.random, var81, ih, jq);
		}

		for (int var82 = 0; var82 < 10; var82++) {
			int ji = i + this.random.nextInt(16) + 8;
			int jr = this.random.nextInt(128);
			int jz = j + this.random.nextInt(16) + 8;
			new SugarCanePatchFeature().generate(this.world, this.random, ji, jr, jz);
		}

		if (this.random.nextInt(32) == 0) {
			int var83 = i + this.random.nextInt(16) + 8;
			int jj = this.random.nextInt(128);
			int js = j + this.random.nextInt(16) + 8;
			new PumpkinPatchFeature().generate(this.world, this.random, var83, jj, js);
		}

		int var84 = 0;
		if (biome == Biome.DESERT) {
			var84 += 10;
		}

		for (int jk = 0; jk < var84; jk++) {
			int jt = i + this.random.nextInt(16) + 8;
			int ja = this.random.nextInt(128);
			int jf = j + this.random.nextInt(16) + 8;
			new CactusPatchFeature().generate(this.world, this.random, jt, ja, jf);
		}

		for (int var94 = 0; var94 < 50; var94++) {
			int ju = i + this.random.nextInt(16) + 8;
			int jb = this.random.nextInt(this.random.nextInt(120) + 8);
			int jg = j + this.random.nextInt(16) + 8;
			new SpringFeature(Block.FLOWING_WATER.id).generate(this.world, this.random, ju, jb, jg);
		}

		for (int var95 = 0; var95 < 20; var95++) {
			int jv = i + this.random.nextInt(16) + 8;
			int jc = this.random.nextInt(this.random.nextInt(this.random.nextInt(112) + 8) + 8);
			int jh = j + this.random.nextInt(16) + 8;
			new SpringFeature(Block.FLOWING_LAVA.id).generate(this.world, this.random, jv, jc, jh);
		}

		this.temperatures = this.world.getBiomeSource().create(this.temperatures, i + 8, j + 8, 16, 16);

		for (int var96 = i + 8; var96 < i + 8 + 16; var96++) {
			for (int jw = j + 8; jw < j + 8 + 16; jw++) {
				int jd = var96 - (i + 8);
				int ki = jw - (j + 8);
				int kj = this.world.getTopSolidBlockY(var96, jw);
				double e89 = this.temperatures[jd * 16 + ki] - (kj - 64) / 64.0 * 0.3;
				if (e89 < 0.5
					&& kj > 0
					&& kj < 128
					&& this.world.isAir(var96, kj, jw)
					&& this.world.getMaterial(var96, kj - 1, jw).blocksMovement()
					&& this.world.getMaterial(var96, kj - 1, jw) != Material.ICE) {
					this.world.setBlock(var96, kj, jw, Block.SNOW.id);
				}
			}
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
		return "RandomLevelSource";
	}
}
