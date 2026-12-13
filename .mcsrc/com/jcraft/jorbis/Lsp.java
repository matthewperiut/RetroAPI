package com.jcraft.jorbis;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class Lsp {
	static final float M_PI = (float) Math.PI;

	static void lsp_to_curve(float[] fs, int[] is, int i, int j, float[] gs, int k, float f, float g) {
		float f9 = (float) Math.PI / j;

		for (int i8 = 0; i8 < k; i8++) {
			gs[i8] = Lookup.coslook(gs[i8]);
		}

		int j10 = k / 2 * 2;
		int var18 = 0;

		while (var18 < i) {
			int k11 = is[var18];
			float g12 = 0.70710677F;
			float h = 0.70710677F;
			float i14 = Lookup.coslook(f9 * k11);

			for (int l = 0; l < j10; l += 2) {
				h *= gs[l] - i14;
				g12 *= gs[l + 1] - i14;
			}

			if ((k & 1) != 0) {
				h *= gs[k - 1] - i14;
				h *= h;
				g12 *= g12 * (1.0F - i14 * i14);
			} else {
				h *= h * (1.0F + i14);
				g12 *= g12 * (1.0F - i14);
			}

			h = g12 + h;
			int var25 = Float.floatToIntBits(h);
			int m = 2147483647 & var25;
			int n = 0;
			if (m < 2139095040 && m != 0) {
				if (m < 8388608) {
					h = (float)(h * 3.3554432E7);
					var25 = Float.floatToIntBits(h);
					m = 2147483647 & var25;
					n = -25;
				}

				n += (m >>> 23) - 126;
				var25 = var25 & -2139095041 | 1056964608;
				h = Float.intBitsToFloat(var25);
			}

			h = Lookup.fromdBlook(f * Lookup.invsqlook(h) * Lookup.invsq2explook(n + k) - g);

			do {
				fs[var18++] *= h;
			} while (var18 < i && is[var18] == k11);
		}
	}
}
