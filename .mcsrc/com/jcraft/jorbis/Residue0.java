package com.jcraft.jorbis;

import com.jcraft.jogg.Buffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class Residue0 extends FuncResidue {
	private static int[][][] _01inverse_partword = new int[2][][];
	static int[][] _2inverse_partword = (int[][])null;

	@Override
	void pack(Object object, Buffer buffer) {
		Residue0.InfoResidue0 infoResidue0 = (Residue0.InfoResidue0)object;
		int i = 0;
		buffer.write(infoResidue0.begin, 24);
		buffer.write(infoResidue0.end, 24);
		buffer.write(infoResidue0.grouping - 1, 24);
		buffer.write(infoResidue0.partitions - 1, 6);
		buffer.write(infoResidue0.groupbook, 8);

		for (int j = 0; j < infoResidue0.partitions; j++) {
			int k = infoResidue0.secondstages[j];
			if (Util.ilog(k) > 3) {
				buffer.write(k, 3);
				buffer.write(1, 1);
				buffer.write(k >>> 3, 5);
			} else {
				buffer.write(k, 4);
			}

			i += Util.icount(k);
		}

		for (int var7 = 0; var7 < i; var7++) {
			buffer.write(infoResidue0.booklist[var7], 8);
		}
	}

	@Override
	Object unpack(Info info, Buffer buffer) {
		int i = 0;
		Residue0.InfoResidue0 infoResidue0 = new Residue0.InfoResidue0();
		infoResidue0.begin = buffer.read(24);
		infoResidue0.end = buffer.read(24);
		infoResidue0.grouping = buffer.read(24) + 1;
		infoResidue0.partitions = buffer.read(6) + 1;
		infoResidue0.groupbook = buffer.read(8);

		for (int j = 0; j < infoResidue0.partitions; j++) {
			int k = buffer.read(3);
			if (buffer.read(1) != 0) {
				k |= buffer.read(5) << 3;
			}

			infoResidue0.secondstages[j] = k;
			i += Util.icount(k);
		}

		for (int var7 = 0; var7 < i; var7++) {
			infoResidue0.booklist[var7] = buffer.read(8);
		}

		if (infoResidue0.groupbook >= info.books) {
			this.free_info(infoResidue0);
			return null;
		}

		for (int var8 = 0; var8 < i; var8++) {
			if (infoResidue0.booklist[var8] >= info.books) {
				this.free_info(infoResidue0);
				return null;
			}
		}

		return infoResidue0;
	}

	@Override
	Object look(DspState dspState, InfoMode infoMode, Object object) {
		Residue0.InfoResidue0 infoResidue0 = (Residue0.InfoResidue0)object;
		Residue0.LookResidue0 lookResidue0 = new Residue0.LookResidue0();
		int i = 0;
		int k = 0;
		lookResidue0.info = infoResidue0;
		lookResidue0.map = infoMode.mapping;
		lookResidue0.parts = infoResidue0.partitions;
		lookResidue0.fullbooks = dspState.fullbooks;
		lookResidue0.phrasebook = dspState.fullbooks[infoResidue0.groupbook];
		int j = lookResidue0.phrasebook.dim;
		lookResidue0.partbooks = new int[lookResidue0.parts][];

		for (int l = 0; l < lookResidue0.parts; l++) {
			int m = infoResidue0.secondstages[l];
			int o = Util.ilog(m);
			if (o != 0) {
				if (o > k) {
					k = o;
				}

				lookResidue0.partbooks[l] = new int[o];

				for (int q = 0; q < o; q++) {
					if ((m & 1 << q) != 0) {
						lookResidue0.partbooks[l][q] = infoResidue0.booklist[i++];
					}
				}
			}
		}

		lookResidue0.partvals = (int)Math.rint(Math.pow(lookResidue0.parts, j));
		lookResidue0.stages = k;
		lookResidue0.decodemap = new int[lookResidue0.partvals][];

		for (int var14 = 0; var14 < lookResidue0.partvals; var14++) {
			int n = var14;
			int p = lookResidue0.partvals / lookResidue0.parts;
			lookResidue0.decodemap[var14] = new int[j];

			for (int r = 0; r < j; r++) {
				int s = n / p;
				n -= s * p;
				p /= lookResidue0.parts;
				lookResidue0.decodemap[var14][r] = s;
			}
		}

		return lookResidue0;
	}

	@Override
	void free_info(Object object) {
	}

	@Override
	void free_look(Object object) {
	}

	static synchronized int _01inverse(Block block, Object object, float[][] fs, int i, int j) {
		Residue0.LookResidue0 lookResidue0 = (Residue0.LookResidue0)object;
		Residue0.InfoResidue0 infoResidue0 = lookResidue0.info;
		int n = infoResidue0.grouping;
		int o = lookResidue0.phrasebook.dim;
		int p = infoResidue0.end - infoResidue0.begin;
		int q = p / n;
		int r = (q + o - 1) / o;
		if (_01inverse_partword.length < i) {
			_01inverse_partword = new int[i][][];
		}

		for (int j6 = 0; j6 < i; j6++) {
			if (_01inverse_partword[j6] == null || _01inverse_partword[j6].length < r) {
				_01inverse_partword[j6] = new int[r][];
			}
		}

		for (int m = 0; m < lookResidue0.stages; m++) {
			int i5 = 0;

			for (int l = 0; i5 < q; l++) {
				if (m == 0) {
					for (int var20 = 0; var20 < i; var20++) {
						int s = lookResidue0.phrasebook.decode(block.opb);
						if (s == -1) {
							return 0;
						}

						_01inverse_partword[var20][l] = lookResidue0.decodemap[s];
						if (_01inverse_partword[var20][l] == null) {
							return 0;
						}
					}
				}

				for (int k = 0; k < o && i5 < q; i5++) {
					for (int var21 = 0; var21 < i; var21++) {
						int t = infoResidue0.begin + i5 * n;
						int u = _01inverse_partword[var21][l][k];
						if ((infoResidue0.secondstages[u] & 1 << m) != 0) {
							CodeBook codeBook = lookResidue0.fullbooks[lookResidue0.partbooks[u][m]];
							if (codeBook != null) {
								if (j == 0) {
									if (codeBook.decodevs_add(fs[var21], t, block.opb, n) == -1) {
										return 0;
									}
								} else if (j == 1 && codeBook.decodev_add(fs[var21], t, block.opb, n) == -1) {
									return 0;
								}
							}
						}
					}

					k++;
				}
			}
		}

		return 0;
	}

	static synchronized int _2inverse(Block block, Object object, float[][] fs, int i) {
		Residue0.LookResidue0 lookResidue0 = (Residue0.LookResidue0)object;
		Residue0.InfoResidue0 infoResidue0 = lookResidue0.info;
		int m = infoResidue0.grouping;
		int n = lookResidue0.phrasebook.dim;
		int o = infoResidue0.end - infoResidue0.begin;
		int p = o / m;
		int q = (p + n - 1) / n;
		if (_2inverse_partword == null || _2inverse_partword.length < q) {
			_2inverse_partword = new int[q][];
		}

		for (int l = 0; l < lookResidue0.stages; l++) {
			int i4 = 0;

			for (int k = 0; i4 < p; k++) {
				if (l == 0) {
					int r = lookResidue0.phrasebook.decode(block.opb);
					if (r == -1) {
						return 0;
					}

					_2inverse_partword[k] = lookResidue0.decodemap[r];
					if (_2inverse_partword[k] == null) {
						return 0;
					}
				}

				for (int j = 0; j < n && i4 < p; i4++) {
					int s = infoResidue0.begin + i4 * m;
					int t = _2inverse_partword[k][j];
					if ((infoResidue0.secondstages[t] & 1 << l) != 0) {
						CodeBook codeBook = lookResidue0.fullbooks[lookResidue0.partbooks[t][l]];
						if (codeBook != null && codeBook.decodevv_add(fs, s, i, block.opb, m) == -1) {
							return 0;
						}
					}

					j++;
				}
			}
		}

		return 0;
	}

	@Override
	int inverse(Block block, Object object, float[][] fs, int[] is, int i) {
		int i6 = 0;

		for (int j = 0; j < i; j++) {
			if (is[j] != 0) {
				fs[i6++] = fs[j];
			}
		}

		return i6 != 0 ? _01inverse(block, object, fs, i6, 0) : 0;
	}

	@Environment(EnvType.CLIENT)
	class InfoResidue0 {
		int begin;
		int end;
		int grouping;
		int partitions;
		int groupbook;
		int[] secondstages = new int[64];
		int[] booklist = new int[256];
		float[] entmax = new float[64];
		float[] ampmax = new float[64];
		int[] subgrp = new int[64];
		int[] blimit = new int[64];
	}

	@Environment(EnvType.CLIENT)
	class LookResidue0 {
		Residue0.InfoResidue0 info;
		int map;
		int parts;
		int stages;
		CodeBook[] fullbooks;
		CodeBook phrasebook;
		int[][] partbooks;
		int partvals;
		int[][] decodemap;
		int postbits;
		int phrasebits;
		int frames;
	}
}
