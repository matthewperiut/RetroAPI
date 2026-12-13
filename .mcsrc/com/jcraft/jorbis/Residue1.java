package com.jcraft.jorbis;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class Residue1 extends Residue0 {
	@Override
	int inverse(Block block, Object object, float[][] fs, int[] is, int i) {
		int i6 = 0;

		for (int j = 0; j < i; j++) {
			if (is[j] != 0) {
				fs[i6++] = fs[j];
			}
		}

		return i6 != 0 ? _01inverse(block, object, fs, i6, 1) : 0;
	}
}
