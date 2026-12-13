package com.jcraft.jorbis;

import com.jcraft.jogg.Buffer;
import com.jcraft.jogg.Packet;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Block {
	float[][] pcm = new float[0][];
	Buffer opb = new Buffer();
	int lW;
	int W;
	int nW;
	int pcmend;
	int mode;
	int eofflag;
	long granulepos;
	long sequence;
	DspState vd;
	int glue_bits;
	int time_bits;
	int floor_bits;
	int res_bits;

	public Block(DspState dspState) {
		this.vd = dspState;
		if (dspState.analysisp != 0) {
			this.opb.writeinit();
		}
	}

	public void init(DspState dspState) {
		this.vd = dspState;
	}

	public int clear() {
		if (this.vd != null && this.vd.analysisp != 0) {
			this.opb.writeclear();
		}

		return 0;
	}

	public int synthesis(Packet packet) {
		Info info = this.vd.vi;
		this.opb.readinit(packet.packet_base, packet.packet, packet.bytes);
		if (this.opb.read(1) != 0) {
			return -1;
		}

		int i = this.opb.read(this.vd.modebits);
		if (i == -1) {
			return -1;
		}

		this.mode = i;
		this.W = info.mode_param[this.mode].blockflag;
		if (this.W != 0) {
			this.lW = this.opb.read(1);
			this.nW = this.opb.read(1);
			if (this.nW == -1) {
				return -1;
			}
		} else {
			this.lW = 0;
			this.nW = 0;
		}

		this.granulepos = packet.granulepos;
		this.sequence = packet.packetno - 3L;
		this.eofflag = packet.e_o_s;
		this.pcmend = info.blocksizes[this.W];
		if (this.pcm.length < info.channels) {
			this.pcm = new float[info.channels][];
		}

		for (int j = 0; j < info.channels; j++) {
			if (this.pcm[j] != null && this.pcm[j].length >= this.pcmend) {
				for (int k = 0; k < this.pcmend; k++) {
					this.pcm[j][k] = 0.0F;
				}
			} else {
				this.pcm[j] = new float[this.pcmend];
			}
		}

		int var6 = info.map_type[info.mode_param[this.mode].mapping];
		return FuncMapping.mapping_P[var6].inverse(this, this.vd.mode[this.mode]);
	}
}
