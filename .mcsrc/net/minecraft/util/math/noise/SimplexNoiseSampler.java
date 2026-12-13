package net.minecraft.util.math.noise;

import java.util.Random;

public class SimplexNoiseSampler {
	private static int[][] grads = new int[][]{
		{1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1}, {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}
	};
	private int[] perm = new int[512];
	public double offsetX;
	public double offsetY;
	public double offsetZ;
	private static final double F2 = 0.5 * (Math.sqrt(3.0) - 1.0);
	private static final double G2 = (3.0 - Math.sqrt(3.0)) / 6.0;

	public SimplexNoiseSampler() {
		this(new Random());
	}

	public SimplexNoiseSampler(Random random) {
		this.offsetX = random.nextDouble() * 256.0;
		this.offsetY = random.nextDouble() * 256.0;
		this.offsetZ = random.nextDouble() * 256.0;
		int i = 0;

		while (i < 256) {
			this.perm[i] = i++;
		}

		for (int var5 = 0; var5 < 256; var5++) {
			int j = random.nextInt(256 - var5) + var5;
			int k = this.perm[var5];
			this.perm[var5] = this.perm[j];
			this.perm[j] = k;
			this.perm[var5 + 256] = this.perm[var5];
		}
	}

	private static int fastFloor(double x) {
		return x > 0.0 ? (int)x : (int)x - 1;
	}

	private static double dot(int[] grad, double x, double y) {
		return grad[0] * x + grad[1] * y;
	}

	public void create(double[] map, double x, double z, int width, int depth, double d, double e, double f) {
		int i9 = 0;

		for (int j10 = 0; j10 < width; j10++) {
			double d11 = (x + j10) * d + this.offsetX;

			for (int k12 = 0; k12 < depth; k12++) {
				double e13 = (z + k12) * e + this.offsetY;
				double l20 = (d11 + e13) * F2;
				int l21 = fastFloor(d11 + l20);
				int m22 = fastFloor(e13 + l20);
				double m23 = (l21 + m22) * G2;
				double n24 = l21 - m23;
				double o25 = m22 - m23;
				double p26 = d11 - n24;
				double q27 = e13 - o25;
				int n28;
				int q31;
				if (p26 > q27) {
					n28 = 1;
					q31 = 0;
				} else {
					n28 = 0;
					q31 = 1;
				}

				double r32 = p26 - n28 + G2;
				double s33 = q27 - q31 + G2;
				double t34 = p26 - 1.0 + 2.0 * G2;
				double u35 = q27 - 1.0 + 2.0 * G2;
				int r36 = l21 & 0xFF;
				int s37 = m22 & 0xFF;
				int t38 = this.perm[r36 + this.perm[s37]] % 12;
				int u39 = this.perm[r36 + n28 + this.perm[s37 + q31]] % 12;
				int v40 = this.perm[r36 + 1 + this.perm[s37 + 1]] % 12;
				double v41 = 0.5 - p26 * p26 - q27 * q27;
				double g;
				if (v41 < 0.0) {
					g = 0.0;
				} else {
					v41 *= v41;
					g = v41 * v41 * dot(grads[t38], p26, q27);
				}

				double w = 0.5 - r32 * r32 - s33 * s33;
				double i17;
				if (w < 0.0) {
					i17 = 0.0;
				} else {
					w *= w;
					i17 = w * w * dot(grads[u39], r32, s33);
				}

				double x43 = 0.5 - t34 * t34 - u35 * u35;
				double k19;
				if (x43 < 0.0) {
					k19 = 0.0;
				} else {
					x43 *= x43;
					k19 = x43 * x43 * dot(grads[v40], t34, u35);
				}

				map[i9++] += 70.0 * (g + i17 + k19) * f;
			}
		}
	}
}
