package com.jcraft.jorbis;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class PsyLook {
	int n;
	PsyInfo vi;
	float[][][] tonecurves;
	float[][] peakatt;
	float[][][] noisecurves;
	float[] ath;
	int[] octave;

	void init(PsyInfo psyInfo, int i, int j) {
	}
}
