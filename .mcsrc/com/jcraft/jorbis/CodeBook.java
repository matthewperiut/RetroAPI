package com.jcraft.jorbis;

import com.jcraft.jogg.Buffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class CodeBook {
	int dim;
	int entries;
	StaticCodeBook c = new StaticCodeBook();
	float[] valuelist;
	int[] codelist;
	CodeBook.DecodeAux decode_tree;
	private int[] t = new int[15];

	int encode(int i, Buffer buffer) {
		buffer.write(this.codelist[i], this.c.lengthlist[i]);
		return this.c.lengthlist[i];
	}

	int errorv(float[] fs) {
		int i = this.best(fs, 1);

		for (int j = 0; j < this.dim; j++) {
			fs[j] = this.valuelist[i * this.dim + j];
		}

		return i;
	}

	int encodev(int i, float[] fs, Buffer buffer) {
		for (int i4 = 0; i4 < this.dim; i4++) {
			fs[i4] = this.valuelist[i * this.dim + i4];
		}

		return this.encode(i, buffer);
	}

	int encodevs(float[] fs, Buffer buffer, int i, int j) {
		int i5 = this.besterror(fs, i, j);
		return this.encode(i5, buffer);
	}

	synchronized int decodevs_add(float[] fs, int i, Buffer buffer, int j) {
		int i5 = j / this.dim;
		if (this.t.length < i5) {
			this.t = new int[i5];
		}

		for (int k = 0; k < i5; k++) {
			int j6 = this.decode(buffer);
			if (j6 == -1) {
				return -1;
			}

			this.t[k] = j6 * this.dim;
		}

		int var10 = 0;

		for (int m = 0; var10 < this.dim; m += i5) {
			for (int l = 0; l < i5; l++) {
				fs[i + m + l] = fs[i + m + l] + this.valuelist[this.t[l] + var10];
			}

			var10++;
		}

		return 0;
	}

	int decodev_add(float[] fs, int i, Buffer buffer, int j) {
		if (this.dim > 8) {
			int i5 = 0;

			while (i5 < j) {
				int m = this.decode(buffer);
				if (m == -1) {
					return -1;
				}

				int o = m * this.dim;
				int k = 0;

				while (k < this.dim) {
					int var10002 = i5++;
					fs[i + var10002] = fs[i + var10002] + this.valuelist[o + k++];
				}
			}
		} else {
			int j6 = 0;

			while (j6 < j) {
				int n = this.decode(buffer);
				if (n == -1) {
					return -1;
				}

				int p = n * this.dim;
				int l = 0;
				switch (this.dim) {
					case 0:
					default:
						break;
					case 8:
						int var23 = j6++;
						fs[i + var23] = fs[i + var23] + this.valuelist[p + l++];
					case 7:
						int var25 = j6++;
						fs[i + var25] = fs[i + var25] + this.valuelist[p + l++];
					case 6:
						int var27 = j6++;
						fs[i + var27] = fs[i + var27] + this.valuelist[p + l++];
					case 5:
						int var29 = j6++;
						fs[i + var29] = fs[i + var29] + this.valuelist[p + l++];
					case 4:
						int var31 = j6++;
						fs[i + var31] = fs[i + var31] + this.valuelist[p + l++];
					case 3:
						int var33 = j6++;
						fs[i + var33] = fs[i + var33] + this.valuelist[p + l++];
					case 2:
						int var35 = j6++;
						fs[i + var35] = fs[i + var35] + this.valuelist[p + l++];
					case 1:
						int var37 = j6++;
						fs[i + var37] = fs[i + var37] + this.valuelist[p + l++];
				}
			}
		}

		return 0;
	}

	int decodev_set(float[] fs, int i, Buffer buffer, int j) {
		int i5 = 0;

		while (i5 < j) {
			int k = this.decode(buffer);
			if (k == -1) {
				return -1;
			}

			int l = k * this.dim;
			int j6 = 0;

			while (j6 < this.dim) {
				fs[i + i5++] = this.valuelist[l + j6++];
			}
		}

		return 0;
	}

	int decodevv_add(float[][] fs, int i, int j, Buffer buffer, int k) {
		int l = 0;
		int i6 = i / j;

		while (i6 < (i + k) / j) {
			int k8 = this.decode(buffer);
			if (k8 == -1) {
				return -1;
			}

			int m = k8 * this.dim;

			for (int j7 = 0; j7 < this.dim; j7++) {
				int var10001 = l++;
				fs[var10001][i6] = fs[var10001][i6] + this.valuelist[m + j7];
				if (l == j) {
					l = 0;
					i6++;
				}
			}
		}

		return 0;
	}

	int decode(Buffer buffer) {
		int i = 0;
		CodeBook.DecodeAux decodeAux = this.decode_tree;
		int j = buffer.look(decodeAux.tabn);
		if (j >= 0) {
			i = decodeAux.tab[j];
			buffer.adv(decodeAux.tabl[j]);
			if (i <= 0) {
				return -i;
			}
		}

		do {
			switch (buffer.read1()) {
				case -1:
				default:
					return -1;
				case 0:
					i = decodeAux.ptr0[i];
					break;
				case 1:
					i = decodeAux.ptr1[i];
			}
		} while (i > 0);

		return -i;
	}

	int decodevs(float[] fs, int i, Buffer buffer, int j, int k) {
		int i6 = this.decode(buffer);
		if (i6 == -1) {
			return -1;
		}

		switch (k) {
			case -1:
				int var10 = 0;
				int m = 0;

				while (var10 < this.dim) {
					fs[i + m] = this.valuelist[i6 * this.dim + var10];
					var10++;
					m += j;
				}
				break;
			case 0:
				int var9 = 0;
				int n = 0;

				while (var9 < this.dim) {
					fs[i + n] = fs[i + n] + this.valuelist[i6 * this.dim + var9];
					var9++;
					n += j;
				}
				break;
			case 1:
				int l = 0;
				int o = 0;

				while (l < this.dim) {
					fs[i + o] = fs[i + o] * this.valuelist[i6 * this.dim + l];
					l++;
					o += j;
				}
		}

		return i6;
	}

	int best(float[] fs, int i) {
		int i3 = -1;
		float f = 0.0F;
		int j = 0;

		for (int k = 0; k < this.entries; k++) {
			if (this.c.lengthlist[k] > 0) {
				float g = dist(this.dim, this.valuelist, j, fs, i);
				if (i3 == -1 || g < f) {
					f = g;
					i3 = k;
				}
			}

			j += this.dim;
		}

		return i3;
	}

	int besterror(float[] fs, int i, int j) {
		int i4 = this.best(fs, i);
		switch (j) {
			case 0:
				int var8 = 0;

				for (int l = 0; var8 < this.dim; l += i) {
					fs[l] -= this.valuelist[i4 * this.dim + var8];
					var8++;
				}
				break;
			case 1:
				int k = 0;

				for (int m = 0; k < this.dim; m += i) {
					float f = this.valuelist[i4 * this.dim + k];
					if (f == 0.0F) {
						fs[m] = 0.0F;
					} else {
						fs[m] /= f;
					}

					k++;
				}
		}

		return i4;
	}

	void clear() {
	}

	private static float dist(int i, float[] fs, int j, float[] gs, int k) {
		float f = 0.0F;

		for (int i6 = 0; i6 < i; i6++) {
			float g = fs[j + i6] - gs[i6 * k];
			f += g * g;
		}

		return f;
	}

	int init_decode(StaticCodeBook staticCodeBook) {
		this.c = staticCodeBook;
		this.entries = staticCodeBook.entries;
		this.dim = staticCodeBook.dim;
		this.valuelist = staticCodeBook.unquantize();
		this.decode_tree = this.make_decode_tree();
		if (this.decode_tree == null) {
			this.clear();
			return -1;
		} else {
			return 0;
		}
	}

	static int[] make_words(int[] is, int i) {
		int[] is2 = new int[33];
		int[] js = new int[i];

		for (int i4 = 0; i4 < i; i4++) {
			int j = is[i4];
			if (j > 0) {
				int l = is2[j];
				if (j < 32 && l >>> j != 0) {
					return null;
				}

				js[i4] = l;

				for (int n = j; n > 0; n--) {
					if ((is2[n] & 1) != 0) {
						if (n == 1) {
							is2[1]++;
						} else {
							is2[n] = is2[n - 1] << 1;
						}
						break;
					}

					is2[n]++;
				}

				for (int var12 = j + 1; var12 < 33 && is2[var12] >>> 1 == l; var12++) {
					l = is2[var12];
					is2[var12] = is2[var12 - 1] << 1;
				}
			}
		}

		for (int var8 = 0; var8 < i; var8++) {
			int k = 0;

			for (int m = 0; m < is[var8]; m++) {
				k <<= 1;
				k |= js[var8] >>> m & 1;
			}

			js[var8] = k;
		}

		return js;
	}

	CodeBook.DecodeAux make_decode_tree() {
		int i = 0;
		CodeBook.DecodeAux decodeAux = new CodeBook.DecodeAux();
		int[] is = decodeAux.ptr0 = new int[this.entries * 2];
		int[] js = decodeAux.ptr1 = new int[this.entries * 2];
		int[] ks = make_words(this.c.lengthlist, this.c.entries);
		if (ks == null) {
			return null;
		}

		decodeAux.aux = this.entries * 2;

		for (int j = 0; j < this.entries; j++) {
			if (this.c.lengthlist[j] > 0) {
				int k = 0;

				int m;
				for (m = 0; m < this.c.lengthlist[j] - 1; m++) {
					int o = ks[j] >>> m & 1;
					if (o == 0) {
						if (is[k] == 0) {
							is[k] = ++i;
						}

						k = is[k];
					} else {
						if (js[k] == 0) {
							js[k] = ++i;
						}

						k = js[k];
					}
				}

				if ((ks[j] >>> m & 1) == 0) {
					is[k] = -j;
				} else {
					js[k] = -j;
				}
			}
		}

		decodeAux.tabn = Util.ilog(this.entries) - 4;
		if (decodeAux.tabn < 5) {
			decodeAux.tabn = 5;
		}

		int var10 = 1 << decodeAux.tabn;
		decodeAux.tab = new int[var10];
		decodeAux.tabl = new int[var10];

		for (int l = 0; l < var10; l++) {
			int n = 0;
			int p = 0;

			for (p = 0; p < decodeAux.tabn && (n > 0 || p == 0); p++) {
				if ((l & 1 << p) != 0) {
					n = js[n];
				} else {
					n = is[n];
				}
			}

			decodeAux.tab[l] = n;
			decodeAux.tabl[l] = p;
		}

		return decodeAux;
	}

	@Environment(EnvType.CLIENT)
	class DecodeAux {
		int[] tab;
		int[] tabl;
		int tabn;
		int[] ptr0;
		int[] ptr1;
		int aux;
	}
}
