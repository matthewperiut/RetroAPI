package net.minecraft.util.math.noise;

import java.util.Random;

public class PerlinNoiseSampler extends NoiseSampler {
	private int[] perm = new int[512];
	public double offsetX;
	public double offsetY;
	public double offsetZ;

	public PerlinNoiseSampler() {
		this(new Random());
	}

	public PerlinNoiseSampler(Random random) {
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

	public double sample(double x, double y, double z) {
		double d = x + this.offsetX;
		double e = y + this.offsetY;
		double f = z + this.offsetZ;
		int i7 = (int)d;
		int j = (int)e;
		int k = (int)f;
		if (d < i7) {
			i7--;
		}

		if (e < j) {
			j--;
		}

		if (f < k) {
			k--;
		}

		int l = i7 & 0xFF;
		int m = j & 0xFF;
		int n = k & 0xFF;
		d -= i7;
		e -= j;
		f -= k;
		double g = d * d * d * (d * (d * 6.0 - 15.0) + 10.0);
		double h = e * e * e * (e * (e * 6.0 - 15.0) + 10.0);
		double i15 = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
		int o = this.perm[l] + m;
		int p = this.perm[o] + n;
		int q = this.perm[o + 1] + n;
		int r = this.perm[l + 1] + m;
		int s = this.perm[r] + n;
		int t = this.perm[r + 1] + n;
		return this.lerp(
			i15,
			this.lerp(
				h,
				this.lerp(g, this.gradCoord(this.perm[p], d, e, f), this.gradCoord(this.perm[s], d - 1.0, e, f)),
				this.lerp(g, this.gradCoord(this.perm[q], d, e - 1.0, f), this.gradCoord(this.perm[t], d - 1.0, e - 1.0, f))
			),
			this.lerp(
				h,
				this.lerp(g, this.gradCoord(this.perm[p + 1], d, e, f - 1.0), this.gradCoord(this.perm[s + 1], d - 1.0, e, f - 1.0)),
				this.lerp(g, this.gradCoord(this.perm[q + 1], d, e - 1.0, f - 1.0), this.gradCoord(this.perm[t + 1], d - 1.0, e - 1.0, f - 1.0))
			)
		);
	}

	public final double lerp(double x, double y, double t) {
		return y + x * (t - y);
	}

	public final double gradCoord(int i, double x, double y) {
		int i4 = i & 15;
		double d = (1 - ((i4 & 8) >> 3)) * x;
		double e = i4 < 4 ? 0.0 : (i4 != 12 && i4 != 14 ? y : x);
		return ((i4 & 1) == 0 ? d : -d) + ((i4 & 2) == 0 ? e : -e);
	}

	public final double gradCoord(int i, double x, double y, double z) {
		int i5 = i & 15;
		double d = i5 < 8 ? x : y;
		double e = i5 < 4 ? y : (i5 != 12 && i5 != 14 ? z : x);
		return ((i5 & 1) == 0 ? d : -d) + ((i5 & 2) == 0 ? e : -e);
	}

	public double sample(double x, double y) {
		return this.sample(x, y, 0.0);
	}

	public void create(double[] map, double x, double y, double z, int width, int height, int depth, double d, double e, double f, double g) {
		if (height == 1) {
			int var64 = 0;
			int var66 = 0;
			int l16 = 0;
			int m17 = 0;
			double var72 = 0.0;
			double f22 = 0.0;
			int s25 = 0;
			double g27 = 1.0 / g;

			for (int v30 = 0; v30 < width; v30++) {
				double i31 = (x + v30) * d + this.offsetX;
				int w33 = (int)i31;
				if (i31 < w33) {
					w33--;
				}

				int x35 = w33 & 0xFF;
				i31 -= w33;
				double l36 = i31 * i31 * i31 * (i31 * (i31 * 6.0 - 15.0) + 10.0);

				for (int y38 = 0; y38 < depth; y38++) {
					double n40 = (z + y38) * f + this.offsetZ;
					int a = (int)n40;
					if (n40 < a) {
						a--;
					}

					int c = a & 0xFF;
					n40 -= a;
					double p46 = n40 * n40 * n40 * (n40 * (n40 * 6.0 - 15.0) + 10.0);
					var64 = this.perm[x35] + 0;
					var66 = this.perm[var64] + c;
					l16 = this.perm[x35 + 1] + 0;
					m17 = this.perm[l16] + c;
					var72 = this.lerp(l36, this.gradCoord(this.perm[var66], i31, n40), this.gradCoord(this.perm[m17], i31 - 1.0, 0.0, n40));
					f22 = this.lerp(l36, this.gradCoord(this.perm[var66 + 1], i31, 0.0, n40 - 1.0), this.gradCoord(this.perm[m17 + 1], i31 - 1.0, 0.0, n40 - 1.0));
					double r48 = this.lerp(p46, var72, f22);
					map[s25++] += r48 * g27;
				}
			}
		} else {
			int j13 = 0;
			double d15 = 1.0 / g;
			int n18 = -1;
			int o20 = 0;
			int p21 = 0;
			int q23 = 0;
			int r24 = 0;
			int t26 = 0;
			int u28 = 0;
			double h29 = 0.0;
			double j32 = 0.0;
			double k34 = 0.0;
			double m37 = 0.0;

			for (int z39 = 0; z39 < width; z39++) {
				double o41 = (x + z39) * d + this.offsetX;
				int b = (int)o41;
				if (o41 < b) {
					b--;
				}

				int d45 = b & 0xFF;
				o41 -= b;
				double q47 = o41 * o41 * o41 * (o41 * (o41 * 6.0 - 15.0) + 10.0);

				for (int e49 = 0; e49 < depth; e49++) {
					double s50 = (z + e49) * f + this.offsetZ;
					int f51 = (int)s50;
					if (s50 < f51) {
						f51--;
					}

					int g52 = f51 & 0xFF;
					s50 -= f51;
					double t53 = s50 * s50 * s50 * (s50 * (s50 * 6.0 - 15.0) + 10.0);

					for (int h54 = 0; h54 < height; h54++) {
						double u55 = (y + h54) * e + this.offsetY;
						int ii = (int)u55;
						if (u55 < ii) {
							ii--;
						}

						int ij = ii & 0xFF;
						u55 -= ii;
						double v58 = u55 * u55 * u55 * (u55 * (u55 * 6.0 - 15.0) + 10.0);
						if (h54 == 0 || ij != n18) {
							n18 = ij;
							o20 = this.perm[d45] + ij;
							p21 = this.perm[o20] + g52;
							q23 = this.perm[o20 + 1] + g52;
							r24 = this.perm[d45 + 1] + ij;
							t26 = this.perm[r24] + g52;
							u28 = this.perm[r24 + 1] + g52;
							h29 = this.lerp(q47, this.gradCoord(this.perm[p21], o41, u55, s50), this.gradCoord(this.perm[t26], o41 - 1.0, u55, s50));
							j32 = this.lerp(q47, this.gradCoord(this.perm[q23], o41, u55 - 1.0, s50), this.gradCoord(this.perm[u28], o41 - 1.0, u55 - 1.0, s50));
							k34 = this.lerp(q47, this.gradCoord(this.perm[p21 + 1], o41, u55, s50 - 1.0), this.gradCoord(this.perm[t26 + 1], o41 - 1.0, u55, s50 - 1.0));
							m37 = this.lerp(q47, this.gradCoord(this.perm[q23 + 1], o41, u55 - 1.0, s50 - 1.0), this.gradCoord(this.perm[u28 + 1], o41 - 1.0, u55 - 1.0, s50 - 1.0));
						}

						double w59 = this.lerp(v58, h29, j32);
						double x60 = this.lerp(v58, k34, m37);
						double y61 = this.lerp(t53, w59, x60);
						map[j13++] += y61 * d15;
					}
				}
			}
		}
	}
}
