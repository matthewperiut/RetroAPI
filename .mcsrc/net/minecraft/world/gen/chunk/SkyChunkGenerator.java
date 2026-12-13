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
import net.minecraft.world.gen.feature.DungeonFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.LakeFeature;
import net.minecraft.world.gen.feature.OreFeature;
import net.minecraft.world.gen.feature.PlantPatchFeature;
import net.minecraft.world.gen.feature.PumpkinPatchFeature;
import net.minecraft.world.gen.feature.SpringFeature;
import net.minecraft.world.gen.feature.SugarCanePatchFeature;

public class SkyChunkGenerator implements ChunkSource {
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

	public SkyChunkGenerator(World world, long seed) {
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
		int i6 = 2;
		int j7 = i6 + 1;
		int k8 = 33;
		int l9 = i6 + 1;
		this.heightMap = this.generateHeightMap(this.heightMap, chunkX * i6, 0, chunkZ * i6, j7, k8, l9);

		for (int m10 = 0; m10 < i6; m10++) {
			for (int n11 = 0; n11 < i6; n11++) {
				for (int o12 = 0; o12 < 32; o12++) {
					double d = 0.25;
					double e = this.heightMap[((m10 + 0) * l9 + n11 + 0) * k8 + o12 + 0];
					double f = this.heightMap[((m10 + 0) * l9 + n11 + 1) * k8 + o12 + 0];
					double g = this.heightMap[((m10 + 1) * l9 + n11 + 0) * k8 + o12 + 0];
					double h = this.heightMap[((m10 + 1) * l9 + n11 + 1) * k8 + o12 + 0];
					double i18 = (this.heightMap[((m10 + 0) * l9 + n11 + 0) * k8 + o12 + 1] - e) * d;
					double j19 = (this.heightMap[((m10 + 0) * l9 + n11 + 1) * k8 + o12 + 1] - f) * d;
					double k20 = (this.heightMap[((m10 + 1) * l9 + n11 + 0) * k8 + o12 + 1] - g) * d;
					double l21 = (this.heightMap[((m10 + 1) * l9 + n11 + 1) * k8 + o12 + 1] - h) * d;

					for (int p22 = 0; p22 < 4; p22++) {
						double m23 = 0.125;
						double n24 = e;
						double o25 = f;
						double p26 = (g - e) * m23;
						double q27 = (h - f) * m23;

						for (int q28 = 0; q28 < 8; q28++) {
							int r29 = q28 + m10 * 8 << 11 | 0 + n11 * 8 << 7 | o12 * 4 + p22;
							int s30 = 128;
							double r31 = 0.125;
							double s32 = n24;
							double t33 = (o25 - n24) * r31;

							for (int t34 = 0; t34 < 8; t34++) {
								int u = 0;
								if (s32 > 0.0) {
									u = Block.STONE.id;
								}

								blocks[r29] = (byte)u;
								r29 += s30;
								s32 += t33;
							}

							n24 += p26;
							o25 += q27;
						}

						e += i18;
						f += j19;
						g += k20;
						h += l21;
					}
				}
			}
		}
	}

	public void buildSurfaces(int chunkX, int chunkZ, byte[] blocks, Biome[] biomes) {
		double d = 0.03125;
		this.sandBuffer = this.perlinNoise2.create(this.sandBuffer, chunkX * 16, chunkZ * 16, 0.0, 16, 16, 1, d, d, 1.0);
		this.gravelBuffer = this.perlinNoise2.create(this.gravelBuffer, chunkX * 16, 109.0134, chunkZ * 16, 16, 1, 16, d, 1.0, d);
		this.depthBuffer = this.perlinNoise3.create(this.depthBuffer, chunkX * 16, chunkZ * 16, 0.0, 16, 16, 1, d * 2.0, d * 2.0, d * 2.0);

		for (int i = 0; i < 16; i++) {
			for (int j = 0; j < 16; j++) {
				Biome biome = biomes[i + j * 16];
				int k = (int)(this.depthBuffer[i + j * 16] / 3.0 + 3.0 + this.random.nextDouble() * 0.25);
				int l = -1;
				int m = biome.topBlockId;
				int n = biome.soilBlockId;

				for (int o = 127; o >= 0; o--) {
					int p = (j * 16 + i) * 128 + o;
					int q = blocks[p];
					if (q == 0) {
						l = -1;
					} else if (q == Block.STONE.id) {
						if (l == -1) {
							if (k <= 0) {
								m = 0;
								n = (byte)Block.STONE.id;
							}

							l = k;
							if (o >= 0) {
								blocks[p] = (byte)m;
							} else {
								blocks[p] = (byte)n;
							}
						} else if (l > 0) {
							l--;
							blocks[p] = (byte)n;
							if (l == 0 && n == Block.SAND.id) {
								l = this.random.nextInt(4);
								n = (byte)Block.SANDSTONE.id;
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
		d *= 2.0;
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
				if (j23 > 1.0) {
					j23 = 1.0;
				}

				j23 /= 8.0;
				j23 = 0.0;
				if (i22 < 0.0) {
					i22 = 0.0;
				}

				i22 += 0.5;
				j23 = j23 * sizeY / 16.0;
				j13++;
				double k24 = sizeY / 2.0;

				for (int p25 = 0; p25 < sizeY; p25++) {
					double l26 = 0.0;
					double m27 = (p25 - k24) * 8.0 / i22;
					if (m27 < 0.0) {
						m27 *= -1.0;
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

					l26 -= 8.0;
					int q31 = 32;
					if (p25 > sizeY - q31) {
						double q32 = (p25 - (sizeY - q31)) / (q31 - 1.0F);
						l26 = l26 * (1.0 - q32) + -30.0 * q32;
					}

					int var60 = 8;
					if (p25 < var60) {
						double r = (var60 - p25) / (var60 - 1.0F);
						l26 = l26 * (1.0 - r) + -30.0 * r;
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

		for (int var26 = 0; var26 < 10; var26++) {
			int q = i + this.random.nextInt(16);
			int d29 = this.random.nextInt(128);
			int io = j + this.random.nextInt(16);
			new ClayOreFeature(32).generate(this.world, this.random, q, d29, io);
		}

		for (int var27 = 0; var27 < 20; var27++) {
			int r = i + this.random.nextInt(16);
			int e30 = this.random.nextInt(128);
			int ip = j + this.random.nextInt(16);
			new OreFeature(Block.DIRT.id, 32).generate(this.world, this.random, r, e30, ip);
		}

		for (int var28 = 0; var28 < 10; var28++) {
			int s = i + this.random.nextInt(16);
			int f = this.random.nextInt(128);
			int iq = j + this.random.nextInt(16);
			new OreFeature(Block.GRAVEL.id, 32).generate(this.world, this.random, s, f, iq);
		}

		for (int var29 = 0; var29 < 20; var29++) {
			int t = i + this.random.nextInt(16);
			int g = this.random.nextInt(128);
			int ir = j + this.random.nextInt(16);
			new OreFeature(Block.COAL_ORE.id, 16).generate(this.world, this.random, t, g, ir);
		}

		for (int var30 = 0; var30 < 20; var30++) {
			int u = i + this.random.nextInt(16);
			int h = this.random.nextInt(64);
			int is = j + this.random.nextInt(16);
			new OreFeature(Block.IRON_ORE.id, 8).generate(this.world, this.random, u, h, is);
		}

		for (int var31 = 0; var31 < 2; var31++) {
			int v = i + this.random.nextInt(16);
			int ii = this.random.nextInt(32);
			int it = j + this.random.nextInt(16);
			new OreFeature(Block.GOLD_ORE.id, 8).generate(this.world, this.random, v, ii, it);
		}

		for (int var32 = 0; var32 < 8; var32++) {
			int w = i + this.random.nextInt(16);
			int ij = this.random.nextInt(16);
			int iu = j + this.random.nextInt(16);
			new OreFeature(Block.REDSTONE_ORE.id, 7).generate(this.world, this.random, w, ij, iu);
		}

		for (int var33 = 0; var33 < 1; var33++) {
			int x23 = i + this.random.nextInt(16);
			int ik = this.random.nextInt(16);
			int iv = j + this.random.nextInt(16);
			new OreFeature(Block.DIAMOND_ORE.id, 7).generate(this.world, this.random, x23, ik, iv);
		}

		for (int var34 = 0; var34 < 1; var34++) {
			int y = i + this.random.nextInt(16);
			int il = this.random.nextInt(16) + this.random.nextInt(16);
			int iw = j + this.random.nextInt(16);
			new OreFeature(Block.LAPIS_ORE.id, 6).generate(this.world, this.random, y, il, iw);
		}

		d9 = 0.5;
		int var35 = (int)((this.forestNoise.sample(i * d9, j * d9) / 8.0 + this.random.nextDouble() * 4.0 + 4.0) / 3.0);
		int z25 = 0;
		if (this.random.nextInt(10) == 0) {
			z25++;
		}

		if (biome == Biome.FOREST) {
			z25 += var35 + 5;
		}

		if (biome == Biome.RAINFOREST) {
			z25 += var35 + 5;
		}

		if (biome == Biome.SEASONAL_FOREST) {
			z25 += var35 + 2;
		}

		if (biome == Biome.TAIGA) {
			z25 += var35 + 5;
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
			int if = j + this.random.nextInt(16) + 8;
			Feature feature = biome.getRandomTreeFeature(this.random);
			feature.prepare(1.0, 1.0, 1.0);
			feature.generate(this.world, this.random, ix, this.world.getTopY(ix, if), if);
		}

		for (int var60 = 0; var60 < 2; var60++) {
			int iy = i + this.random.nextInt(16) + 8;
			int ig = this.random.nextInt(128);
			int jq = j + this.random.nextInt(16) + 8;
			new PlantPatchFeature(Block.DANDELION.id).generate(this.world, this.random, iy, ig, jq);
		}

		if (this.random.nextInt(2) == 0) {
			int var61 = i + this.random.nextInt(16) + 8;
			int iz = this.random.nextInt(128);
			int ih = j + this.random.nextInt(16) + 8;
			new PlantPatchFeature(Block.ROSE.id).generate(this.world, this.random, var61, iz, ih);
		}

		if (this.random.nextInt(4) == 0) {
			int var62 = i + this.random.nextInt(16) + 8;
			int ia = this.random.nextInt(128);
			int ji = j + this.random.nextInt(16) + 8;
			new PlantPatchFeature(Block.BROWN_MUSHROOM.id).generate(this.world, this.random, var62, ia, ji);
		}

		if (this.random.nextInt(8) == 0) {
			int var63 = i + this.random.nextInt(16) + 8;
			int ib = this.random.nextInt(128);
			int jj = j + this.random.nextInt(16) + 8;
			new PlantPatchFeature(Block.RED_MUSHROOM.id).generate(this.world, this.random, var63, ib, jj);
		}

		for (int var64 = 0; var64 < 10; var64++) {
			int ic = i + this.random.nextInt(16) + 8;
			int jk = this.random.nextInt(128);
			int jr = j + this.random.nextInt(16) + 8;
			new SugarCanePatchFeature().generate(this.world, this.random, ic, jk, jr);
		}

		if (this.random.nextInt(32) == 0) {
			int var65 = i + this.random.nextInt(16) + 8;
			int id = this.random.nextInt(128);
			int jl = j + this.random.nextInt(16) + 8;
			new PumpkinPatchFeature().generate(this.world, this.random, var65, id, jl);
		}

		int var66 = 0;
		if (biome == Biome.DESERT) {
			var66 += 10;
		}

		for (int ie = 0; ie < var66; ie++) {
			int jm = i + this.random.nextInt(16) + 8;
			int js = this.random.nextInt(128);
			int jw = j + this.random.nextInt(16) + 8;
			new CactusPatchFeature().generate(this.world, this.random, jm, js, jw);
		}

		for (int var84 = 0; var84 < 50; var84++) {
			int jn = i + this.random.nextInt(16) + 8;
			int jt = this.random.nextInt(this.random.nextInt(120) + 8);
			int jx = j + this.random.nextInt(16) + 8;
			new SpringFeature(Block.FLOWING_WATER.id).generate(this.world, this.random, jn, jt, jx);
		}

		for (int var85 = 0; var85 < 20; var85++) {
			int jo = i + this.random.nextInt(16) + 8;
			int ju = this.random.nextInt(this.random.nextInt(this.random.nextInt(112) + 8) + 8);
			int jy = j + this.random.nextInt(16) + 8;
			new SpringFeature(Block.FLOWING_LAVA.id).generate(this.world, this.random, jo, ju, jy);
		}

		this.temperatures = this.world.getBiomeSource().create(this.temperatures, i + 8, j + 8, 16, 16);

		for (int var86 = i + 8; var86 < i + 8 + 16; var86++) {
			for (int jp = j + 8; jp < j + 8 + 16; jp++) {
				int jv = var86 - (i + 8);
				int jz = jp - (j + 8);
				int ja = this.world.getTopSolidBlockY(var86, jp);
				double e80 = this.temperatures[jv * 16 + jz] - (ja - 64) / 64.0 * 0.3;
				if (e80 < 0.5
					&& ja > 0
					&& ja < 128
					&& this.world.isAir(var86, ja, jp)
					&& this.world.getMaterial(var86, ja - 1, jp).blocksMovement()
					&& this.world.getMaterial(var86, ja - 1, jp) != Material.ICE) {
					this.world.setBlock(var86, ja, jp, Block.SNOW.id);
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
