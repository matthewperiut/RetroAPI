package net.minecraft.util.math.noise;

import java.util.Random;

public class OctavePerlinNoiseSampler extends NoiseSampler {
	private PerlinNoiseSampler[] octaveSamplers;
	private int octaves;

	public OctavePerlinNoiseSampler(Random random, int i) {
		this.octaves = i;
		this.octaveSamplers = new PerlinNoiseSampler[i];

		for (int i3 = 0; i3 < i; i3++) {
			this.octaveSamplers[i3] = new PerlinNoiseSampler(random);
		}
	}

	public double sample(double x, double y) {
		double d = 0.0;
		double e = 1.0;

		for (int i = 0; i < this.octaves; i++) {
			d += this.octaveSamplers[i].sample(x * e, y * e) / e;
			e /= 2.0;
		}

		return d;
	}

	public double[] create(double[] map, double x, double y, double z, int width, int height, int depth, double d, double e, double f) {
		if (map == null) {
			map = new double[width * height * depth];
		} else {
			for (int i = 0; i < map.length; i++) {
				map[i] = 0.0;
			}
		}

		double d12 = 1.0;

		for (int j = 0; j < this.octaves; j++) {
			this.octaveSamplers[j].create(map, x, y, z, width, height, depth, d * d12, e * d12, f * d12, d12);
			d12 /= 2.0;
		}

		return map;
	}

	public double[] create(double[] map, int x, int z, int width, int depth, double d, double e, double f) {
		return this.create(map, x, 10.0, z, width, 1, depth, d, 1.0, e);
	}
}
