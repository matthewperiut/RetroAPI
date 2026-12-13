package com.jcraft.jorbis;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class Mdct {
	int n;
	int log2n;
	float[] trig;
	int[] bitrev;
	float scale;
	float[] _x = new float[1024];
	float[] _w = new float[1024];

	void init(int i) {
		this.bitrev = new int[i / 4];
		this.trig = new float[i + i / 4];
		this.log2n = (int)Math.rint(Math.log(i) / Math.log(2.0));
		this.n = i;
		int i2 = 0;
		int j = 1;
		int k = i2 + i / 2;
		int l = k + 1;
		int m = k + i / 2;
		int n = m + 1;

		for (int o = 0; o < i / 4; o++) {
			this.trig[i2 + o * 2] = (float)Math.cos(Math.PI / i * (4 * o));
			this.trig[j + o * 2] = (float)(-Math.sin(Math.PI / i * (4 * o)));
			this.trig[k + o * 2] = (float)Math.cos(Math.PI / (2 * i) * (2 * o + 1));
			this.trig[l + o * 2] = (float)Math.sin(Math.PI / (2 * i) * (2 * o + 1));
		}

		for (int var13 = 0; var13 < i / 8; var13++) {
			this.trig[m + var13 * 2] = (float)Math.cos(Math.PI / i * (4 * var13 + 2));
			this.trig[n + var13 * 2] = (float)(-Math.sin(Math.PI / i * (4 * var13 + 2)));
		}

		int var14 = (1 << this.log2n - 1) - 1;
		int p = 1 << this.log2n - 2;

		for (int q = 0; q < i / 8; q++) {
			int r = 0;

			for (int s = 0; p >>> s != 0; s++) {
				if ((p >>> s & q) != 0) {
					r |= 1 << s;
				}
			}

			this.bitrev[q * 2] = ~r & var14;
			this.bitrev[q * 2 + 1] = r;
		}

		this.scale = 4.0F / i;
	}

	void clear() {
	}

	void forward(float[] fs, float[] gs) {
	}

	synchronized void backward(float[] fs, float[] gs) {
		if (this._x.length < this.n / 2) {
			this._x = new float[this.n / 2];
		}

		if (this._w.length < this.n / 2) {
			this._w = new float[this.n / 2];
		}

		float[] fs3 = this._x;
		float[] gs4 = this._w;
		int i = this.n >>> 1;
		int j = this.n >>> 2;
		int k = this.n >>> 3;
		int l = 1;
		int m = 0;
		int n = i;

		for (int o = 0; o < k; o++) {
			n -= 2;
			fs3[m++] = -fs[l + 2] * this.trig[n + 1] - fs[l] * this.trig[n];
			fs3[m++] = fs[l] * this.trig[n + 1] - fs[l + 2] * this.trig[n];
			l += 4;
		}

		l = i - 4;

		for (int var24 = 0; var24 < k; var24++) {
			n -= 2;
			fs3[m++] = fs[l] * this.trig[n + 1] + fs[l + 2] * this.trig[n];
			fs3[m++] = fs[l] * this.trig[n] - fs[l + 2] * this.trig[n + 1];
			l -= 4;
		}

		float[] hs = this.mdct_kernel(fs3, gs4, this.n, i, j, k);
		int var22 = 0;
		n = i;
		int var25 = j;
		int p = var25 - 1;
		int q = j + i;
		int r = q - 1;

		for (int s = 0; s < j; s++) {
			float f = hs[var22] * this.trig[n + 1] - hs[var22 + 1] * this.trig[n];
			float g = -(hs[var22] * this.trig[n] + hs[var22 + 1] * this.trig[n + 1]);
			gs[var25] = -f;
			gs[p] = f;
			gs[q] = g;
			gs[r] = g;
			var25++;
			p--;
			q++;
			r--;
			var22 += 2;
			n += 2;
		}
	}

	private float[] mdct_kernel(float[] fs, float[] gs, int i, int j, int k, int l) {
		int i7 = k;
		int j8 = 0;
		int k9 = k;
		int l10 = j;

		for (int m11 = 0; m11 < k; m11++) {
			float f = fs[i7] - fs[j8];
			gs[k9 + m11] = fs[i7++] + fs[j8++];
			float g = fs[i7] - fs[j8];
			l10 -= 4;
			gs[m11++] = f * this.trig[l10] + g * this.trig[l10 + 1];
			gs[m11] = g * this.trig[l10] - f * this.trig[l10 + 1];
			gs[k9 + m11] = fs[i7++] + fs[j8++];
		}

		for (int var32 = 0; var32 < this.log2n - 3; var32++) {
			int n13 = i >>> var32 + 2;
			int p16 = 1 << var32 + 3;
			int r18 = j - 2;
			l10 = 0;

			for (int u = 0; u < n13 >>> 2; u++) {
				int w = r18;
				k9 = w - (n13 >> 1);
				float h = this.trig[l10];
				float l30 = this.trig[l10 + 1];
				r18 -= 2;
				n13++;

				for (int y = 0; y < 2 << var32; y++) {
					float n32 = gs[w] - gs[k9];
					fs[w] = gs[w] + gs[k9];
					float var10000 = gs[++w];
					k9++;
					float j28 = var10000 - gs[k9];
					fs[w] = gs[w] + gs[k9];
					fs[k9] = j28 * h - n32 * l30;
					fs[k9 - 1] = n32 * h + j28 * l30;
					w -= n13;
					k9 -= n13;
				}

				n13--;
				l10 += p16;
			}

			float[] fs20 = gs;
			gs = fs;
			fs = fs20;
		}

		int var33 = i;
		int o14 = 0;
		int q17 = 0;
		int s19 = j - 1;

		for (int t = 0; t < l; t++) {
			int v = this.bitrev[o14++];
			int x = this.bitrev[o14++];
			float i27 = gs[v] - gs[x + 1];
			float k29 = gs[v - 1] + gs[x];
			float m31 = gs[v] + gs[x + 1];
			float o33 = gs[v - 1] - gs[x];
			float p35 = i27 * this.trig[var33];
			float q36 = k29 * this.trig[var33++];
			float r37 = i27 * this.trig[var33];
			float s38 = k29 * this.trig[var33++];
			fs[q17++] = (m31 + r37 + q36) * 0.5F;
			fs[s19--] = (-o33 + s38 - p35) * 0.5F;
			fs[q17++] = (o33 + s38 - p35) * 0.5F;
			fs[s19--] = (m31 - r37 - q36) * 0.5F;
		}

		return fs;
	}
}
