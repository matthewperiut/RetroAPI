package com.jcraft.jorbis;

import com.jcraft.jogg.Buffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
class Mapping0 extends FuncMapping {
	static int seq = 0;
	float[][] pcmbundle = (float[][])null;
	int[] zerobundle = null;
	int[] nonzero = null;
	Object[] floormemo = null;

	@Override
	void free_info(Object object) {
	}

	@Override
	void free_look(Object object) {
	}

	@Override
	Object look(DspState dspState, InfoMode infoMode, Object object) {
		Info info = dspState.vi;
		Mapping0.LookMapping0 lookMapping0 = new Mapping0.LookMapping0();
		Mapping0.InfoMapping0 infoMapping0 = lookMapping0.map = (Mapping0.InfoMapping0)object;
		lookMapping0.mode = infoMode;
		lookMapping0.time_look = new Object[infoMapping0.submaps];
		lookMapping0.floor_look = new Object[infoMapping0.submaps];
		lookMapping0.residue_look = new Object[infoMapping0.submaps];
		lookMapping0.time_func = new FuncTime[infoMapping0.submaps];
		lookMapping0.floor_func = new FuncFloor[infoMapping0.submaps];
		lookMapping0.residue_func = new FuncResidue[infoMapping0.submaps];

		for (int i = 0; i < infoMapping0.submaps; i++) {
			int j = infoMapping0.timesubmap[i];
			int k = infoMapping0.floorsubmap[i];
			int l = infoMapping0.residuesubmap[i];
			lookMapping0.time_func[i] = FuncTime.time_P[info.time_type[j]];
			lookMapping0.time_look[i] = lookMapping0.time_func[i].look(dspState, infoMode, info.time_param[j]);
			lookMapping0.floor_func[i] = FuncFloor.floor_P[info.floor_type[k]];
			lookMapping0.floor_look[i] = lookMapping0.floor_func[i].look(dspState, infoMode, info.floor_param[k]);
			lookMapping0.residue_func[i] = FuncResidue.residue_P[info.residue_type[l]];
			lookMapping0.residue_look[i] = lookMapping0.residue_func[i].look(dspState, infoMode, info.residue_param[l]);
		}

		if (info.psys != 0 && dspState.analysisp != 0) {
		}

		lookMapping0.ch = info.channels;
		return lookMapping0;
	}

	@Override
	void pack(Info info, Object object, Buffer buffer) {
		Mapping0.InfoMapping0 infoMapping0 = (Mapping0.InfoMapping0)object;
		if (infoMapping0.submaps > 1) {
			buffer.write(1, 1);
			buffer.write(infoMapping0.submaps - 1, 4);
		} else {
			buffer.write(0, 1);
		}

		if (infoMapping0.coupling_steps > 0) {
			buffer.write(1, 1);
			buffer.write(infoMapping0.coupling_steps - 1, 8);

			for (int i = 0; i < infoMapping0.coupling_steps; i++) {
				buffer.write(infoMapping0.coupling_mag[i], Util.ilog2(info.channels));
				buffer.write(infoMapping0.coupling_ang[i], Util.ilog2(info.channels));
			}
		} else {
			buffer.write(0, 1);
		}

		buffer.write(0, 2);
		if (infoMapping0.submaps > 1) {
			for (int j = 0; j < info.channels; j++) {
				buffer.write(infoMapping0.chmuxlist[j], 4);
			}
		}

		for (int k = 0; k < infoMapping0.submaps; k++) {
			buffer.write(infoMapping0.timesubmap[k], 8);
			buffer.write(infoMapping0.floorsubmap[k], 8);
			buffer.write(infoMapping0.residuesubmap[k], 8);
		}
	}

	@Override
	Object unpack(Info info, Buffer buffer) {
		Mapping0.InfoMapping0 infoMapping0 = new Mapping0.InfoMapping0();
		if (buffer.read(1) != 0) {
			infoMapping0.submaps = buffer.read(4) + 1;
		} else {
			infoMapping0.submaps = 1;
		}

		if (buffer.read(1) != 0) {
			infoMapping0.coupling_steps = buffer.read(8) + 1;

			for (int i = 0; i < infoMapping0.coupling_steps; i++) {
				int l = infoMapping0.coupling_mag[i] = buffer.read(Util.ilog2(info.channels));
				int m = infoMapping0.coupling_ang[i] = buffer.read(Util.ilog2(info.channels));
				if (l < 0 || m < 0 || l == m || l >= info.channels || m >= info.channels) {
					infoMapping0.free();
					return null;
				}
			}
		}

		if (buffer.read(2) > 0) {
			infoMapping0.free();
			return null;
		}

		if (infoMapping0.submaps > 1) {
			for (int j = 0; j < info.channels; j++) {
				infoMapping0.chmuxlist[j] = buffer.read(4);
				if (infoMapping0.chmuxlist[j] >= infoMapping0.submaps) {
					infoMapping0.free();
					return null;
				}
			}
		}

		for (int k = 0; k < infoMapping0.submaps; k++) {
			infoMapping0.timesubmap[k] = buffer.read(8);
			if (infoMapping0.timesubmap[k] >= info.times) {
				infoMapping0.free();
				return null;
			}

			infoMapping0.floorsubmap[k] = buffer.read(8);
			if (infoMapping0.floorsubmap[k] >= info.floors) {
				infoMapping0.free();
				return null;
			}

			infoMapping0.residuesubmap[k] = buffer.read(8);
			if (infoMapping0.residuesubmap[k] >= info.residues) {
				infoMapping0.free();
				return null;
			}
		}

		return infoMapping0;
	}

	@Override
	synchronized int inverse(Block block, Object object) {
		DspState dspState = block.vd;
		Info info = dspState.vi;
		Mapping0.LookMapping0 lookMapping0 = (Mapping0.LookMapping0)object;
		Mapping0.InfoMapping0 infoMapping0 = lookMapping0.map;
		InfoMode infoMode = lookMapping0.mode;
		int i = block.pcmend = info.blocksizes[block.W];
		float[] fs = dspState.window[block.W][block.lW][block.nW][infoMode.windowtype];
		if (this.pcmbundle == null || this.pcmbundle.length < info.channels) {
			this.pcmbundle = new float[info.channels][];
			this.nonzero = new int[info.channels];
			this.zerobundle = new int[info.channels];
			this.floormemo = new Object[info.channels];
		}

		for (int j = 0; j < info.channels; j++) {
			float[] gs = block.pcm[j];
			int l = infoMapping0.chmuxlist[j];
			this.floormemo[j] = lookMapping0.floor_func[l].inverse1(block, lookMapping0.floor_look[l], this.floormemo[j]);
			if (this.floormemo[j] != null) {
				this.nonzero[j] = 1;
			} else {
				this.nonzero[j] = 0;
			}

			for (int q = 0; q < i / 2; q++) {
				gs[q] = 0.0F;
			}
		}

		for (int var16 = 0; var16 < infoMapping0.coupling_steps; var16++) {
			if (this.nonzero[infoMapping0.coupling_mag[var16]] != 0 || this.nonzero[infoMapping0.coupling_ang[var16]] != 0) {
				this.nonzero[infoMapping0.coupling_mag[var16]] = 1;
				this.nonzero[infoMapping0.coupling_ang[var16]] = 1;
			}
		}

		for (int var17 = 0; var17 < infoMapping0.submaps; var17++) {
			int k = 0;

			for (int m = 0; m < info.channels; m++) {
				if (infoMapping0.chmuxlist[m] == var17) {
					if (this.nonzero[m] != 0) {
						this.zerobundle[k] = 1;
					} else {
						this.zerobundle[k] = 0;
					}

					this.pcmbundle[k++] = block.pcm[m];
				}
			}

			lookMapping0.residue_func[var17].inverse(block, lookMapping0.residue_look[var17], this.pcmbundle, this.zerobundle, k);
		}

		for (int var18 = infoMapping0.coupling_steps - 1; var18 >= 0; var18--) {
			float[] hs = block.pcm[infoMapping0.coupling_mag[var18]];
			float[] ls = block.pcm[infoMapping0.coupling_ang[var18]];

			for (int r = 0; r < i / 2; r++) {
				float f = hs[r];
				float g = ls[r];
				if (f > 0.0F) {
					if (g > 0.0F) {
						hs[r] = f;
						ls[r] = f - g;
					} else {
						ls[r] = f;
						hs[r] = f + g;
					}
				} else if (g > 0.0F) {
					hs[r] = f;
					ls[r] = f + g;
				} else {
					ls[r] = f;
					hs[r] = f - g;
				}
			}
		}

		for (int var19 = 0; var19 < info.channels; var19++) {
			float[] is = block.pcm[var19];
			int n = infoMapping0.chmuxlist[var19];
			lookMapping0.floor_func[n].inverse2(block, lookMapping0.floor_look[n], this.floormemo[var19], is);
		}

		for (int var20 = 0; var20 < info.channels; var20++) {
			float[] js = block.pcm[var20];
			((Mdct)dspState.transform[block.W][0]).backward(js, js);
		}

		for (int var21 = 0; var21 < info.channels; var21++) {
			float[] ks = block.pcm[var21];
			if (this.nonzero[var21] != 0) {
				for (int o = 0; o < i; o++) {
					ks[o] *= fs[o];
				}
			} else {
				for (int p = 0; p < i; p++) {
					ks[p] = 0.0F;
				}
			}
		}

		return 0;
	}

	@Environment(EnvType.CLIENT)
	class InfoMapping0 {
		int submaps;
		int[] chmuxlist = new int[256];
		int[] timesubmap = new int[16];
		int[] floorsubmap = new int[16];
		int[] residuesubmap = new int[16];
		int[] psysubmap = new int[16];
		int coupling_steps;
		int[] coupling_mag = new int[256];
		int[] coupling_ang = new int[256];

		void free() {
			this.chmuxlist = null;
			this.timesubmap = null;
			this.floorsubmap = null;
			this.residuesubmap = null;
			this.psysubmap = null;
			this.coupling_mag = null;
			this.coupling_ang = null;
		}
	}

	@Environment(EnvType.CLIENT)
	class LookMapping0 {
		InfoMode mode;
		Mapping0.InfoMapping0 map;
		Object[] time_look;
		Object[] floor_look;
		Object[] floor_state;
		Object[] residue_look;
		PsyLook[] psy_look;
		FuncTime[] time_func;
		FuncFloor[] floor_func;
		FuncResidue[] residue_func;
		int ch;
		float[][] decay;
		int lastframe;
	}
}
