package com.jcraft.jorbis;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class Residue2 extends Residue0 {
	@Override
	int inverse(Block block, Object object, float[][] fs, int[] is, int i) {
		int i6 = 0;
		i6 = 0;

		while (i6 < i && is[i6] == 0) {
			i6++;
		}

		return i6 == i ? 0 : _2inverse(block, object, fs, i);
	}
}
