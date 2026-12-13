package com.jcraft.jogg;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Page {
	private static int[] crc_lookup = new int[256];
	public byte[] header_base;
	public int header;
	public int header_len;
	public byte[] body_base;
	public int body;
	public int body_len;

	private static int crc_entry(int i) {
		int i1 = i << 24;

		for (int j = 0; j < 8; j++) {
			if ((i1 & -2147483648) != 0) {
				i1 = i1 << 1 ^ 79764919;
			} else {
				i1 <<= 1;
			}
		}

		return i1 & -1;
	}

	int version() {
		return this.header_base[this.header + 4] & 0xFF;
	}

	int continued() {
		return this.header_base[this.header + 5] & 1;
	}

	public int bos() {
		return this.header_base[this.header + 5] & 2;
	}

	public int eos() {
		return this.header_base[this.header + 5] & 4;
	}

	public long granulepos() {
		long l = this.header_base[this.header + 13] & 0xFF;
		l = l << 8 | this.header_base[this.header + 12] & 0xFF;
		l = l << 8 | this.header_base[this.header + 11] & 0xFF;
		l = l << 8 | this.header_base[this.header + 10] & 0xFF;
		l = l << 8 | this.header_base[this.header + 9] & 0xFF;
		l = l << 8 | this.header_base[this.header + 8] & 0xFF;
		l = l << 8 | this.header_base[this.header + 7] & 0xFF;
		return l << 8 | this.header_base[this.header + 6] & 0xFF;
	}

	public int serialno() {
		return this.header_base[this.header + 14] & 0xFF
			| (this.header_base[this.header + 15] & 0xFF) << 8
			| (this.header_base[this.header + 16] & 0xFF) << 16
			| (this.header_base[this.header + 17] & 0xFF) << 24;
	}

	int pageno() {
		return this.header_base[this.header + 18] & 0xFF
			| (this.header_base[this.header + 19] & 0xFF) << 8
			| (this.header_base[this.header + 20] & 0xFF) << 16
			| (this.header_base[this.header + 21] & 0xFF) << 24;
	}

	void checksum() {
		int i = 0;

		for (int j = 0; j < this.header_len; j++) {
			i = i << 8 ^ crc_lookup[i >>> 24 & 0xFF ^ this.header_base[this.header + j] & 0xFF];
		}

		for (int var3 = 0; var3 < this.body_len; var3++) {
			i = i << 8 ^ crc_lookup[i >>> 24 & 0xFF ^ this.body_base[this.body + var3] & 0xFF];
		}

		this.header_base[this.header + 22] = (byte)i;
		this.header_base[this.header + 23] = (byte)(i >>> 8);
		this.header_base[this.header + 24] = (byte)(i >>> 16);
		this.header_base[this.header + 25] = (byte)(i >>> 24);
	}

	public Page copy() {
		return this.copy(new Page());
	}

	public Page copy(Page page) {
		byte[] bs = new byte[this.header_len];
		System.arraycopy(this.header_base, this.header, bs, 0, this.header_len);
		page.header_len = this.header_len;
		page.header_base = bs;
		page.header = 0;
		bs = new byte[this.body_len];
		System.arraycopy(this.body_base, this.body, bs, 0, this.body_len);
		page.body_len = this.body_len;
		page.body_base = bs;
		page.body = 0;
		return page;
	}

	static {
		for (int i = 0; i < crc_lookup.length; i++) {
			crc_lookup[i] = crc_entry(i);
		}
	}
}
