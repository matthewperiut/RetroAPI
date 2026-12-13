package com.jcraft.jorbis;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class Util {
	static int ilog(int i) {
		int i1 = 0;

		while (i != 0) {
			i1++;
			i >>>= 1;
		}

		return i1;
	}

	static int ilog2(int i) {
		int i1 = 0;

		while (i > 1) {
			i1++;
			i >>>= 1;
		}

		return i1;
	}

	static int icount(int i) {
		int i1 = 0;

		while (i != 0) {
			i1 += i & 1;
			i >>>= 1;
		}

		return i1;
	}
}
