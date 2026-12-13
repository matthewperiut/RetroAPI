package net.minecraft.util.math.noise;

import java.util.Random;

public class OctaveSimplexNoiseSampler extends NoiseSampler {
	private SimplexNoiseSampler[] octaveSamplers;
	private int octaves;

	public OctaveSimplexNoiseSampler(Random random, int octaves) {
		this.octaves = octaves;
		this.octaveSamplers = new SimplexNoiseSampler[octaves];

		for (int i = 0; i < octaves; i++) {
			this.octaveSamplers[i] = new SimplexNoiseSampler(random);
		}
	}

	public double[] sample(double[] map, double x, double y, int width, int height, double d, double e, double f) {
		return this.sample(map, x, y, width, height, d, e, f, 0.5);
	}

	public double[] sample(double[] map, double x, double y, int width, int height, double d, double e, double f, double g) {
		d /= 1.5;
		e /= 1.5;
		if (map != null && map.length >= width * height) {
			for (int i = 0; i < map.length; i++) {
				map[i] = 0.0;
			}
		} else {
			map = new double[width * height];
		}

		double d11 = 1.0;
		double e12 = 1.0;

		for (int j = 0; j < this.octaves; j++) {
			this.octaveSamplers[j].create(map, x, y, width, height, d * e12, e * e12, 0.55 / d11);
			e12 *= f;
			d11 *= g;
		}

		return map;
	}
}
