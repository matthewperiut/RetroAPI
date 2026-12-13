package net.minecraft.world.biome.source;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.noise.OctaveSimplexNoiseSampler;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

public class BiomeSource {
	private OctaveSimplexNoiseSampler temperatureSampler;
	private OctaveSimplexNoiseSampler downfallSampler;
	private OctaveSimplexNoiseSampler weirdnessSampler;
	public double[] temperatureMap;
	public double[] downfallMap;
	public double[] weirdnessMap;
	public Biome[] biomes;

	protected BiomeSource() {
	}

	public BiomeSource(World world) {
		this.temperatureSampler = new OctaveSimplexNoiseSampler(new Random(world.getSeed() * 9871L), 4);
		this.downfallSampler = new OctaveSimplexNoiseSampler(new Random(world.getSeed() * 39811L), 4);
		this.weirdnessSampler = new OctaveSimplexNoiseSampler(new Random(world.getSeed() * 543321L), 2);
	}

	public Biome getBiome(ChunkPos chunkPos) {
		return this.getBiome(chunkPos.x << 4, chunkPos.z << 4);
	}

	public Biome getBiome(int x, int z) {
		return this.getBiomesInArea(x, z, 1, 1)[0];
	}

	@Environment(EnvType.CLIENT)
	public double getTemperature(int x, int z) {
		this.temperatureMap = this.temperatureSampler.sample(this.temperatureMap, x, z, 1, 1, 0.025F, 0.025F, 0.5);
		return this.temperatureMap[0];
	}

	public Biome[] getBiomesInArea(int x, int z, int width, int depth) {
		this.biomes = this.getBiomesInArea(this.biomes, x, z, width, depth);
		return this.biomes;
	}

	public double[] create(double[] map, int x, int z, int width, int depth) {
		if (map == null || map.length < width * depth) {
			map = new double[width * depth];
		}

		map = this.temperatureSampler.sample(map, x, z, width, depth, 0.025F, 0.025F, 0.25);
		this.weirdnessMap = this.weirdnessSampler.sample(this.weirdnessMap, x, z, width, depth, 0.25, 0.25, 0.5882352941176471);
		int i = 0;

		for (int j = 0; j < width; j++) {
			for (int k = 0; k < depth; k++) {
				double d = this.weirdnessMap[i] * 1.1 + 0.5;
				double e = 0.01;
				double f = 1.0 - e;
				double g = (map[i] * 0.15 + 0.7) * f + d * e;
				g = 1.0 - (1.0 - g) * (1.0 - g);
				if (g < 0.0) {
					g = 0.0;
				}

				if (g > 1.0) {
					g = 1.0;
				}

				map[i] = g;
				i++;
			}
		}

		return map;
	}

	public Biome[] getBiomesInArea(Biome[] biomes, int x, int z, int width, int depth) {
		if (biomes == null || biomes.length < width * depth) {
			biomes = new Biome[width * depth];
		}

		this.temperatureMap = this.temperatureSampler.sample(this.temperatureMap, x, z, width, width, 0.025F, 0.025F, 0.25);
		this.downfallMap = this.downfallSampler.sample(this.downfallMap, x, z, width, width, 0.05F, 0.05F, 0.3333333333333333);
		this.weirdnessMap = this.weirdnessSampler.sample(this.weirdnessMap, x, z, width, width, 0.25, 0.25, 0.5882352941176471);
		int i = 0;

		for (int j = 0; j < width; j++) {
			for (int k = 0; k < depth; k++) {
				double d = this.weirdnessMap[i] * 1.1 + 0.5;
				double e = 0.01;
				double f = 1.0 - e;
				double g = (this.temperatureMap[i] * 0.15 + 0.7) * f + d * e;
				e = 0.002;
				f = 1.0 - e;
				double h = (this.downfallMap[i] * 0.15 + 0.5) * f + d * e;
				g = 1.0 - (1.0 - g) * (1.0 - g);
				if (g < 0.0) {
					g = 0.0;
				}

				if (h < 0.0) {
					h = 0.0;
				}

				if (g > 1.0) {
					g = 1.0;
				}

				if (h > 1.0) {
					h = 1.0;
				}

				this.temperatureMap[i] = g;
				this.downfallMap[i] = h;
				biomes[i++] = Biome.getBiome(g, h);
			}
		}

		return biomes;
	}
}
