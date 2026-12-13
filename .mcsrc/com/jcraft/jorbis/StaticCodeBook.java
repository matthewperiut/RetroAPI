package com.jcraft.jorbis;

import com.jcraft.jogg.Buffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
class StaticCodeBook {
	int dim;
	int entries;
	int[] lengthlist;
	int maptype;
	int q_min;
	int q_delta;
	int q_quant;
	int q_sequencep;
	int[] quantlist;
	static final int VQ_FEXP = 10;
	static final int VQ_FMAN = 21;
	static final int VQ_FEXP_BIAS = 768;

	int pack(Buffer buffer) {
		int j = 0;
		buffer.write(5653314, 24);
		buffer.write(this.dim, 16);
		buffer.write(this.entries, 24);
		int i = 1;

		while (i < this.entries && this.lengthlist[i] >= this.lengthlist[i - 1]) {
			i++;
		}

		if (i == this.entries) {
			j = 1;
		}

		if (j != 0) {
			int k = 0;
			buffer.write(1, 1);
			buffer.write(this.lengthlist[0] - 1, 5);

			for (i = 1; i < this.entries; i++) {
				int m = this.lengthlist[i];
				int n = this.lengthlist[i - 1];
				if (m > n) {
					for (int o = n; o < m; o++) {
						buffer.write(i - k, Util.ilog(this.entries - k));
						k = i;
					}
				}
			}

			buffer.write(i - k, Util.ilog(this.entries - k));
		} else {
			buffer.write(0, 1);
			i = 0;

			while (i < this.entries && this.lengthlist[i] != 0) {
				i++;
			}

			if (i == this.entries) {
				buffer.write(0, 1);

				for (int var10 = 0; var10 < this.entries; var10++) {
					buffer.write(this.lengthlist[var10] - 1, 5);
				}
			} else {
				buffer.write(1, 1);

				for (int var11 = 0; var11 < this.entries; var11++) {
					if (this.lengthlist[var11] == 0) {
						buffer.write(0, 1);
					} else {
						buffer.write(1, 1);
						buffer.write(this.lengthlist[var11] - 1, 5);
					}
				}
			}
		}

		buffer.write(this.maptype, 4);
		switch (this.maptype) {
			case 1:
			case 2:
				if (this.quantlist == null) {
					return -1;
				} else {
					buffer.write(this.q_min, 32);
					buffer.write(this.q_delta, 32);
					buffer.write(this.q_quant - 1, 4);
					buffer.write(this.q_sequencep, 1);
					int l = 0;
					switch (this.maptype) {
						case 1:
							l = this.maptype1_quantvals();
							break;
						case 2:
							l = this.entries * this.dim;
					}

					for (int var12 = 0; var12 < l; var12++) {
						buffer.write(Math.abs(this.quantlist[var12]), this.q_quant);
					}
				}
			case 0:
				return 0;
			default:
				return -1;
		}
	}

	int unpack(Buffer buffer) {
		if (buffer.read(24) != 5653314) {
			this.clear();
			return -1;
		}

		this.dim = buffer.read(16);
		this.entries = buffer.read(24);
		if (this.entries == -1) {
			this.clear();
			return -1;
		}

		switch (buffer.read(1)) {
			case 0:
				this.lengthlist = new int[this.entries];
				if (buffer.read(1) != 0) {
					for (int i = 0; i < this.entries; i++) {
						if (buffer.read(1) != 0) {
							int m = buffer.read(5);
							if (m == -1) {
								this.clear();
								return -1;
							}

							this.lengthlist[i] = m + 1;
						} else {
							this.lengthlist[i] = 0;
						}
					}
				} else {
					for (int j = 0; j < this.entries; j++) {
						int n = buffer.read(5);
						if (n == -1) {
							this.clear();
							return -1;
						}

						this.lengthlist[j] = n + 1;
					}
				}
				break;
			case 1:
				int o = buffer.read(5) + 1;
				this.lengthlist = new int[this.entries];

				for (int k = 0; k < this.entries; o++) {
					int q = buffer.read(Util.ilog(this.entries - k));
					if (q == -1) {
						this.clear();
						return -1;
					}

					for (int r = 0; r < q; k++) {
						this.lengthlist[k] = o;
						r++;
					}
				}
				break;
			default:
				return -1;
		}

		switch (this.maptype = buffer.read(4)) {
			case 1:
			case 2:
				this.q_min = buffer.read(32);
				this.q_delta = buffer.read(32);
				this.q_quant = buffer.read(4) + 1;
				this.q_sequencep = buffer.read(1);
				int p = 0;
				switch (this.maptype) {
					case 1:
						p = this.maptype1_quantvals();
						break;
					case 2:
						p = this.entries * this.dim;
				}

				this.quantlist = new int[p];

				for (int var8 = 0; var8 < p; var8++) {
					this.quantlist[var8] = buffer.read(this.q_quant);
				}

				if (this.quantlist[p - 1] == -1) {
					this.clear();
					return -1;
				}
			case 0:
				return 0;
			default:
				this.clear();
				return -1;
		}
	}

	private int maptype1_quantvals() {
		int i = MathHelper.floor(Math.pow(this.entries, 1.0 / this.dim));

		while (true) {
			int j = 1;
			int k = 1;

			for (int l = 0; l < this.dim; l++) {
				j *= i;
				k *= i + 1;
			}

			if (j <= this.entries && k > this.entries) {
				return i;
			}

			if (j > this.entries) {
				i--;
			} else {
				i++;
			}
		}
	}

	void clear() {
	}

	float[] unquantize() {
		if (this.maptype != 1 && this.maptype != 2) {
			return null;
		}

		float f = float32_unpack(this.q_min);
		float g = float32_unpack(this.q_delta);
		float[] fs = new float[this.entries * this.dim];
		switch (this.maptype) {
			case 1:
				int i1 = this.maptype1_quantvals();

				for (int j5 = 0; j5 < this.entries; j5++) {
					float h = 0.0F;
					int l = 1;

					for (int n = 0; n < this.dim; n++) {
						int o = j5 / l % i1;
						float k14 = this.quantlist[o];
						k14 = Math.abs(k14) * g + f + h;
						if (this.q_sequencep != 0) {
							h = k14;
						}

						fs[j5 * this.dim + n] = k14;
						l *= i1;
					}
				}
				break;
			case 2:
				for (int k6 = 0; k6 < this.entries; k6++) {
					float i8 = 0.0F;

					for (int m = 0; m < this.dim; m++) {
						float j12 = this.quantlist[k6 * this.dim + m];
						j12 = Math.abs(j12) * g + f + i8;
						if (this.q_sequencep != 0) {
							i8 = j12;
						}

						fs[k6 * this.dim + m] = j12;
					}
				}
		}

		return fs;
	}

	static long float32_pack(float f) {
		int i = 0;
		if (f < 0.0F) {
			i = Integer.MIN_VALUE;
			f = -f;
		}

		int j = MathHelper.floor(Math.log(f) / Math.log(2.0));
		int k = (int)Math.rint(Math.pow(f, 20 - j));
		j = j + 768 << 21;
		return i | j | k;
	}

	static float float32_unpack(int i) {
		float f = i & 2097151;
		float g = (i & 2145386496) >>> 21;
		if ((i & -2147483648) != 0) {
			f = -f;
		}

		return ldexp(f, (int)g - 20 - 768);
	}

	static float ldexp(float f, int i) {
		return (float)(f * Math.pow(2.0, i));
	}
}
