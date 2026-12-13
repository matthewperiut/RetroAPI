package com.jcraft.jorbis;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class Lpc {
	Drft fft = new Drft();
	int ln;
	int m;

	static float lpc_from_data(float[] fs, float[] gs, int i, int j) {
		float[] fs4 = new float[j + 1];
		int k = j + 1;

		while (k-- != 0) {
			float g = 0.0F;

			for (int i6 = k; i6 < i; i6++) {
				g += fs[i6] * fs[i6 - k];
			}

			fs4[k] = g;
		}

		float f = fs4[0];

		for (int j7 = 0; j7 < j; j7++) {
			float h = -fs4[j7 + 1];
			if (f == 0.0F) {
				for (int l = 0; l < j; l++) {
					gs[l] = 0.0F;
				}

				return 0.0F;
			}

			for (int var11 = 0; var11 < j7; var11++) {
				h -= gs[var11] * fs4[j7 - var11];
			}

			h /= f;
			gs[j7] = h;

			for (k = 0; k < j7 / 2; k++) {
				float i12 = gs[k];
				gs[k] += h * gs[j7 - 1 - k];
				gs[j7 - 1 - k] = gs[j7 - 1 - k] + h * i12;
			}

			if (j7 % 2 != 0) {
				gs[k] += gs[k] * h;
			}

			f = (float)(f * (1.0 - h * h));
		}

		return f;
	}

	float lpc_from_curve(float[] fs, float[] gs) {
		int i = this.ln;
		float[] fs4 = new float[i + i];
		float f = (float)(0.5 / i);

		for (int j = 0; j < i; j++) {
			fs4[j * 2] = fs[j] * f;
			fs4[j * 2 + 1] = 0.0F;
		}

		fs4[i * 2 - 1] = fs[i - 1] * f;
		i *= 2;
		this.fft.backward(fs4);
		int var10 = 0;
		int k = i / 2;

		while (var10 < i / 2) {
			float g = fs4[var10];
			fs4[var10++] = fs4[k];
			fs4[k++] = g;
		}

		return lpc_from_data(fs4, gs, i, this.m);
	}

	void init(int i, int j) {
		this.ln = i;
		this.m = j;
		this.fft.init(i * 2);
	}

	void clear() {
		this.fft.clear();
	}

	static float FAST_HYPOT(float f, float g) {
		return (float)Math.sqrt(f * f + g * g);
	}

	void lpc_to_curve(float[] fs, float[] gs, float f) {
		for (int i4 = 0; i4 < this.ln * 2; i4++) {
			fs[i4] = 0.0F;
		}

		if (f != 0.0F) {
			for (int var10 = 0; var10 < this.m; var10++) {
				fs[var10 * 2 + 1] = gs[var10] / (4.0F * f);
				fs[var10 * 2 + 2] = -gs[var10] / (4.0F * f);
			}

			this.fft.backward(fs);
			int var11 = this.ln * 2;
			float f5 = (float)(1.0 / f);
			fs[0] = (float)(1.0 / (fs[0] * 2.0F + f5));

			for (int j = 1; j < this.ln; j++) {
				float g = fs[j] + fs[var11 - j];
				float h = fs[j] - fs[var11 - j];
				float i9 = g + f5;
				fs[j] = (float)(1.0 / FAST_HYPOT(i9, h));
			}
		}
	}
}
