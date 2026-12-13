package com.jcraft.jorbis;

import com.jcraft.jogg.Buffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
class Floor0 extends FuncFloor {
	float[] lsp = null;

	@Override
	void pack(Object object, Buffer buffer) {
		Floor0.InfoFloor0 infoFloor0 = (Floor0.InfoFloor0)object;
		buffer.write(infoFloor0.order, 8);
		buffer.write(infoFloor0.rate, 16);
		buffer.write(infoFloor0.barkmap, 16);
		buffer.write(infoFloor0.ampbits, 6);
		buffer.write(infoFloor0.ampdB, 8);
		buffer.write(infoFloor0.numbooks - 1, 4);

		for (int i = 0; i < infoFloor0.numbooks; i++) {
			buffer.write(infoFloor0.books[i], 8);
		}
	}

	@Override
	Object unpack(Info info, Buffer buffer) {
		Floor0.InfoFloor0 infoFloor0 = new Floor0.InfoFloor0();
		infoFloor0.order = buffer.read(8);
		infoFloor0.rate = buffer.read(16);
		infoFloor0.barkmap = buffer.read(16);
		infoFloor0.ampbits = buffer.read(6);
		infoFloor0.ampdB = buffer.read(8);
		infoFloor0.numbooks = buffer.read(4) + 1;
		if (infoFloor0.order >= 1 && infoFloor0.rate >= 1 && infoFloor0.barkmap >= 1 && infoFloor0.numbooks >= 1) {
			for (int i = 0; i < infoFloor0.numbooks; i++) {
				infoFloor0.books[i] = buffer.read(8);
				if (infoFloor0.books[i] < 0 || infoFloor0.books[i] >= info.books) {
					return null;
				}
			}

			return infoFloor0;
		} else {
			return null;
		}
	}

	@Override
	Object look(DspState dspState, InfoMode infoMode, Object object) {
		Info info = dspState.vi;
		Floor0.InfoFloor0 infoFloor0 = (Floor0.InfoFloor0)object;
		Floor0.LookFloor0 lookFloor0 = new Floor0.LookFloor0();
		lookFloor0.m = infoFloor0.order;
		lookFloor0.n = info.blocksizes[infoMode.blockflag] / 2;
		lookFloor0.ln = infoFloor0.barkmap;
		lookFloor0.vi = infoFloor0;
		lookFloor0.lpclook.init(lookFloor0.ln, lookFloor0.m);
		float f = lookFloor0.ln / toBARK((float)(infoFloor0.rate / 2.0));
		lookFloor0.linearmap = new int[lookFloor0.n];

		for (int i = 0; i < lookFloor0.n; i++) {
			int j = MathHelper.floor(toBARK((float)(infoFloor0.rate / 2.0 / lookFloor0.n * i)) * f);
			if (j >= lookFloor0.ln) {
				j = lookFloor0.ln;
			}

			lookFloor0.linearmap[i] = j;
		}

		return lookFloor0;
	}

	static float toBARK(float f) {
		return (float)(13.1 * Math.atan(7.4E-4 * f) + 2.24 * Math.atan(f * f * 1.85E-8) + 1.0E-4 * f);
	}

	Object state(Object object) {
		Floor0.EchstateFloor0 echstateFloor0 = new Floor0.EchstateFloor0();
		Floor0.InfoFloor0 infoFloor0 = (Floor0.InfoFloor0)object;
		echstateFloor0.codewords = new int[infoFloor0.order];
		echstateFloor0.curve = new float[infoFloor0.barkmap];
		echstateFloor0.frameno = -1L;
		return echstateFloor0;
	}

	@Override
	void free_info(Object object) {
	}

	@Override
	void free_look(Object object) {
	}

	@Override
	void free_state(Object object) {
	}

	@Override
	int forward(Block block, Object object, float[] fs, float[] gs, Object object2) {
		return 0;
	}

	int inverse(Block block, Object object, float[] fs) {
		Floor0.LookFloor0 lookFloor0 = (Floor0.LookFloor0)object;
		Floor0.InfoFloor0 infoFloor0 = lookFloor0.vi;
		int i = block.opb.read(infoFloor0.ampbits);
		if (i > 0) {
			int j = (1 << infoFloor0.ampbits) - 1;
			float f = (float)i / j * infoFloor0.ampdB;
			int k = block.opb.read(Util.ilog(infoFloor0.numbooks));
			if (k != -1 && k < infoFloor0.numbooks) {
				synchronized (this) {
					if (this.lsp != null && this.lsp.length >= lookFloor0.m) {
						for (int l = 0; l < lookFloor0.m; l++) {
							this.lsp[l] = 0.0F;
						}
					} else {
						this.lsp = new float[lookFloor0.m];
					}

					CodeBook codeBook = block.vd.fullbooks[infoFloor0.books[k]];
					float g = 0.0F;

					for (int m = 0; m < lookFloor0.m; m++) {
						fs[m] = 0.0F;
					}

					for (int var18 = 0; var18 < lookFloor0.m; var18 += codeBook.dim) {
						if (codeBook.decodevs(this.lsp, var18, block.opb, 1, -1) == -1) {
							for (int n = 0; n < lookFloor0.n; n++) {
								fs[n] = 0.0F;
							}

							return 0;
						}
					}

					for (int var19 = 0; var19 < lookFloor0.m; g = this.lsp[var19 - 1]) {
						for (int o = 0; o < codeBook.dim; var19++) {
							this.lsp[var19] = this.lsp[var19] + g;
							o++;
						}
					}

					Lsp.lsp_to_curve(fs, lookFloor0.linearmap, lookFloor0.n, lookFloor0.ln, this.lsp, lookFloor0.m, f, infoFloor0.ampdB);
					return 1;
				}
			}
		}

		return 0;
	}

	@Override
	Object inverse1(Block block, Object object, Object object2) {
		Floor0.LookFloor0 lookFloor0 = (Floor0.LookFloor0)object;
		Floor0.InfoFloor0 infoFloor0 = lookFloor0.vi;
		Object object6 = null;
		if (object2 instanceof float[]) {
			object6 = (float[])object2;
		}

		int i = block.opb.read(infoFloor0.ampbits);
		if (i > 0) {
			int j = (1 << infoFloor0.ampbits) - 1;
			float f = (float)i / j * infoFloor0.ampdB;
			int k = block.opb.read(Util.ilog(infoFloor0.numbooks));
			if (k != -1 && k < infoFloor0.numbooks) {
				CodeBook codeBook = block.vd.fullbooks[infoFloor0.books[k]];
				float g = 0.0F;
				if (object6 != null && ((Object[])object6).length >= lookFloor0.m + 1) {
					for (int l = 0; l < ((Object[])object6).length; l++) {
						((Object[])object6)[l] = 0.0F;
					}
				} else {
					object6 = new float[lookFloor0.m + 1];
				}

				for (int m = 0; m < lookFloor0.m; m += codeBook.dim) {
					if (codeBook.decodev_set((float[])object6, m, block.opb, codeBook.dim) == -1) {
						return null;
					}
				}

				for (int var16 = 0; var16 < lookFloor0.m; g = (float)((Object[])object6)[var16 - 1]) {
					for (int n = 0; n < codeBook.dim; var16++) {
						((Object[])object6)[var16] += g;
						n++;
					}
				}

				((Object[])object6)[lookFloor0.m] = f;
				return object6;
			}
		}

		return null;
	}

	@Override
	int inverse2(Block block, Object object, Object object2, float[] fs) {
		Floor0.LookFloor0 lookFloor0 = (Floor0.LookFloor0)object;
		Floor0.InfoFloor0 infoFloor0 = lookFloor0.vi;
		if (object2 != null) {
			float[] fs7 = (float[])object2;
			float f = fs7[lookFloor0.m];
			Lsp.lsp_to_curve(fs, lookFloor0.linearmap, lookFloor0.n, lookFloor0.ln, fs7, lookFloor0.m, f, infoFloor0.ampdB);
			return 1;
		}

		for (int i = 0; i < lookFloor0.n; i++) {
			fs[i] = 0.0F;
		}

		return 0;
	}

	static float fromdB(float f) {
		return (float)Math.exp(f * 0.11512925);
	}

	static void lsp_to_lpc(float[] fs, float[] gs, int i) {
		int k = i / 2;
		float[] fs6 = new float[k];
		float[] gs7 = new float[k];
		float[] hs = new float[k + 1];
		float[] is = new float[k + 1];
		float[] js = new float[k];
		float[] ks = new float[k];

		for (int i3 = 0; i3 < k; i3++) {
			fs6[i3] = (float)(-2.0 * Math.cos(fs[i3 * 2]));
			gs7[i3] = (float)(-2.0 * Math.cos(fs[i3 * 2 + 1]));
		}

		int j;
		for (j = 0; j < k; j++) {
			hs[j] = 0.0F;
			is[j] = 1.0F;
			js[j] = 0.0F;
			ks[j] = 1.0F;
		}

		is[j] = 1.0F;
		hs[j] = 1.0F;

		for (int var15 = 1; var15 < i + 1; var15++) {
			float g = 0.0F;
			float f = 0.0F;

			for (j = 0; j < k; j++) {
				float h = fs6[j] * is[j] + hs[j];
				hs[j] = is[j];
				is[j] = f;
				f += h;
				h = gs7[j] * ks[j] + js[j];
				js[j] = ks[j];
				ks[j] = g;
				g += h;
			}

			gs[var15 - 1] = (f + is[j] + g - hs[j]) / 2.0F;
			is[j] = f;
			hs[j] = g;
		}
	}

	static void lpc_to_curve(float[] fs, float[] gs, float f, Floor0.LookFloor0 lookFloor0, String string, int i) {
		float[] fs6 = new float[Math.max(lookFloor0.ln * 2, lookFloor0.m * 2 + 2)];
		if (f == 0.0F) {
			for (int i7 = 0; i7 < lookFloor0.n; i7++) {
				fs[i7] = 0.0F;
			}
		} else {
			lookFloor0.lpclook.lpc_to_curve(fs6, gs, f);

			for (int j = 0; j < lookFloor0.n; j++) {
				fs[j] = fs6[lookFloor0.linearmap[j]];
			}
		}
	}

	@Environment(EnvType.CLIENT)
	class EchstateFloor0 {
		int[] codewords;
		float[] curve;
		long frameno;
		long codes;
	}

	@Environment(EnvType.CLIENT)
	class InfoFloor0 {
		int order;
		int rate;
		int barkmap;
		int ampbits;
		int ampdB;
		int numbooks;
		int[] books = new int[16];
	}

	@Environment(EnvType.CLIENT)
	class LookFloor0 {
		int n;
		int ln;
		int m;
		int[] linearmap;
		Floor0.InfoFloor0 vi;
		Lpc lpclook = new Lpc();
	}
}
