package com.jcraft.jorbis;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class DspState {
	static final float M_PI = (float) Math.PI;
	static final int VI_TRANSFORMB = 1;
	static final int VI_WINDOWB = 1;
	int analysisp;
	Info vi;
	int modebits;
	float[][] pcm;
	int pcm_storage;
	int pcm_current;
	int pcm_returned;
	float[] multipliers;
	int envelope_storage;
	int envelope_current;
	int eofflag;
	int lW;
	int W;
	int nW;
	int centerW;
	long granulepos;
	long sequence;
	long glue_bits;
	long time_bits;
	long floor_bits;
	long res_bits;
	float[][][][][] window;
	Object[][] transform = new Object[2][];
	CodeBook[] fullbooks;
	Object[] mode;
	byte[] header;
	byte[] header1;
	byte[] header2;

	public DspState() {
		this.window = new float[2][][][][];
		this.window[0] = new float[2][][][];
		this.window[0][0] = new float[2][][];
		this.window[0][1] = new float[2][][];
		this.window[0][0][0] = new float[2][];
		this.window[0][0][1] = new float[2][];
		this.window[0][1][0] = new float[2][];
		this.window[0][1][1] = new float[2][];
		this.window[1] = new float[2][][][];
		this.window[1][0] = new float[2][][];
		this.window[1][1] = new float[2][][];
		this.window[1][0][0] = new float[2][];
		this.window[1][0][1] = new float[2][];
		this.window[1][1][0] = new float[2][];
		this.window[1][1][1] = new float[2][];
	}

	static float[] window(int i, int j, int k, int l) {
		float[] fs = new float[j];
		switch (i) {
			case 0:
				int i5 = j / 4 - k / 2;
				int k7 = j - j / 4 - l / 2;

				for (int m = 0; m < k; m++) {
					float f = (float)((m + 0.5) / k * (float) Math.PI / 2.0);
					f = (float)Math.sin(f);
					f *= f;
					f = (float)(f * (float) (Math.PI / 2));
					f = (float)Math.sin(f);
					fs[m + i5] = f;
				}

				for (int var9 = i5 + k; var9 < k7; var9++) {
					fs[var9] = 1.0F;
				}

				for (int var10 = 0; var10 < l; var10++) {
					float g = (float)((l - var10 - 0.5) / l * (float) Math.PI / 2.0);
					g = (float)Math.sin(g);
					g *= g;
					g = (float)(g * (float) (Math.PI / 2));
					g = (float)Math.sin(g);
					fs[var10 + k7] = g;
				}

				return fs;
			default:
				return null;
		}
	}

	int init(Info info, boolean bl) {
		this.vi = info;
		this.modebits = Util.ilog2(info.modes);
		this.transform[0] = new Object[1];
		this.transform[1] = new Object[1];
		this.transform[0][0] = new Mdct();
		this.transform[1][0] = new Mdct();
		((Mdct)this.transform[0][0]).init(info.blocksizes[0]);
		((Mdct)this.transform[1][0]).init(info.blocksizes[1]);
		this.window[0][0][0] = new float[1][];
		this.window[0][0][1] = this.window[0][0][0];
		this.window[0][1][0] = this.window[0][0][0];
		this.window[0][1][1] = this.window[0][0][0];
		this.window[1][0][0] = new float[1][];
		this.window[1][0][1] = new float[1][];
		this.window[1][1][0] = new float[1][];
		this.window[1][1][1] = new float[1][];

		for (int i = 0; i < 1; i++) {
			this.window[0][0][0][i] = window(i, info.blocksizes[0], info.blocksizes[0] / 2, info.blocksizes[0] / 2);
			this.window[1][0][0][i] = window(i, info.blocksizes[1], info.blocksizes[0] / 2, info.blocksizes[0] / 2);
			this.window[1][0][1][i] = window(i, info.blocksizes[1], info.blocksizes[0] / 2, info.blocksizes[1] / 2);
			this.window[1][1][0][i] = window(i, info.blocksizes[1], info.blocksizes[1] / 2, info.blocksizes[0] / 2);
			this.window[1][1][1][i] = window(i, info.blocksizes[1], info.blocksizes[1] / 2, info.blocksizes[1] / 2);
		}

		this.fullbooks = new CodeBook[info.books];

		for (int var6 = 0; var6 < info.books; var6++) {
			this.fullbooks[var6] = new CodeBook();
			this.fullbooks[var6].init_decode(info.book_param[var6]);
		}

		this.pcm_storage = 8192;
		this.pcm = new float[info.channels][];

		for (int var7 = 0; var7 < info.channels; var7++) {
			this.pcm[var7] = new float[this.pcm_storage];
		}

		this.lW = 0;
		this.W = 0;
		this.centerW = info.blocksizes[1] / 2;
		this.pcm_current = this.centerW;
		this.mode = new Object[info.modes];

		for (int var8 = 0; var8 < info.modes; var8++) {
			int j = info.mode_param[var8].mapping;
			int k = info.map_type[j];
			this.mode[var8] = FuncMapping.mapping_P[k].look(this, info.mode_param[var8], info.map_param[j]);
		}

		return 0;
	}

	public int synthesis_init(Info info) {
		this.init(info, false);
		this.pcm_returned = this.centerW;
		this.centerW = this.centerW - (info.blocksizes[this.W] / 4 + info.blocksizes[this.lW] / 4);
		this.granulepos = -1L;
		this.sequence = -1L;
		return 0;
	}

	DspState(Info info) {
		this();
		this.init(info, false);
		this.pcm_returned = this.centerW;
		this.centerW = this.centerW - (info.blocksizes[this.W] / 4 + info.blocksizes[this.lW] / 4);
		this.granulepos = -1L;
		this.sequence = -1L;
	}

	public int synthesis_blockin(Block block) {
		if (this.centerW > this.vi.blocksizes[1] / 2 && this.pcm_returned > 8192) {
			int i = this.centerW - this.vi.blocksizes[1] / 2;
			i = this.pcm_returned < i ? this.pcm_returned : i;
			this.pcm_current -= i;
			this.centerW -= i;
			this.pcm_returned -= i;
			if (i != 0) {
				for (int k = 0; k < this.vi.channels; k++) {
					System.arraycopy(this.pcm[k], i, this.pcm[k], 0, this.pcm_current);
				}
			}
		}

		this.lW = this.W;
		this.W = block.W;
		this.nW = -1;
		this.glue_bits = this.glue_bits + block.glue_bits;
		this.time_bits = this.time_bits + block.time_bits;
		this.floor_bits = this.floor_bits + block.floor_bits;
		this.res_bits = this.res_bits + block.res_bits;
		if (this.sequence + 1L != block.sequence) {
			this.granulepos = -1L;
		}

		this.sequence = block.sequence;
		int j = this.vi.blocksizes[this.W];
		int l = this.centerW + this.vi.blocksizes[this.lW] / 4 + j / 4;
		int m = l - j / 2;
		int n = m + j;
		int o = 0;
		int p = 0;
		if (n > this.pcm_storage) {
			this.pcm_storage = n + this.vi.blocksizes[1];

			for (int q = 0; q < this.vi.channels; q++) {
				float[] fs = new float[this.pcm_storage];
				System.arraycopy(this.pcm[q], 0, fs, 0, this.pcm[q].length);
				this.pcm[q] = fs;
			}
		}

		switch (this.W) {
			case 0:
				o = 0;
				p = this.vi.blocksizes[0] / 2;
				break;
			case 1:
				o = this.vi.blocksizes[1] / 4 - this.vi.blocksizes[this.lW] / 4;
				p = o + this.vi.blocksizes[this.lW] / 2;
		}

		for (int r = 0; r < this.vi.channels; r++) {
			int s = m;
			int t = 0;

			for (t = o; t < p; t++) {
				this.pcm[r][s + t] = this.pcm[r][s + t] + block.pcm[r][t];
			}

			while (t < j) {
				this.pcm[r][s + t] = block.pcm[r][t];
				t++;
			}
		}

		if (this.granulepos == -1L) {
			this.granulepos = block.granulepos;
		} else {
			this.granulepos = this.granulepos + (l - this.centerW);
			if (block.granulepos != -1L && this.granulepos != block.granulepos) {
				if (this.granulepos > block.granulepos && block.eofflag != 0) {
					l = (int)(l - (this.granulepos - block.granulepos));
				}

				this.granulepos = block.granulepos;
			}
		}

		this.centerW = l;
		this.pcm_current = n;
		if (block.eofflag != 0) {
			this.eofflag = 1;
		}

		return 0;
	}

	public int synthesis_pcmout(float[][][] fs, int[] is) {
		if (this.pcm_returned >= this.centerW) {
			return 0;
		}

		if (fs != null) {
			for (int i = 0; i < this.vi.channels; i++) {
				is[i] = this.pcm_returned;
			}

			fs[0] = this.pcm;
		}

		return this.centerW - this.pcm_returned;
	}

	public int synthesis_read(int i) {
		if (i != 0 && this.pcm_returned + i > this.centerW) {
			return -1;
		}

		this.pcm_returned += i;
		return 0;
	}

	public void clear() {
	}
}
