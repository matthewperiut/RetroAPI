package com.jcraft.jogg;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SyncState {
	public byte[] data;
	int storage;
	int fill;
	int returned;
	int unsynced;
	int headerbytes;
	int bodybytes;
	private Page pageseek = new Page();
	private byte[] chksum = new byte[4];

	public int clear() {
		this.data = null;
		return 0;
	}

	public int buffer(int i) {
		if (this.returned != 0) {
			this.fill = this.fill - this.returned;
			if (this.fill > 0) {
				System.arraycopy(this.data, this.returned, this.data, 0, this.fill);
			}

			this.returned = 0;
		}

		if (i > this.storage - this.fill) {
			int i2 = i + this.fill + 4096;
			if (this.data != null) {
				byte[] bs = new byte[i2];
				System.arraycopy(this.data, 0, bs, 0, this.data.length);
				this.data = bs;
			} else {
				this.data = new byte[i2];
			}

			this.storage = i2;
		}

		return this.fill;
	}

	public int wrote(int i) {
		if (this.fill + i > this.storage) {
			return -1;
		}

		this.fill += i;
		return 0;
	}

	public int pageseek(Page page) {
		int i = this.returned;
		int l = this.fill - this.returned;
		if (this.headerbytes == 0) {
			if (l < 27) {
				return 0;
			}

			if (this.data[i] != 79 || this.data[i + 1] != 103 || this.data[i + 2] != 103 || this.data[i + 3] != 83) {
				this.headerbytes = 0;
				this.bodybytes = 0;
				int j = 0;

				for (int o = 0; o < l - 1; o++) {
					if (this.data[i + 1 + o] == 79) {
						j = i + 1 + o;
						break;
					}
				}

				if (j == 0) {
					j = this.fill;
				}

				this.returned = j;
				return -(j - i);
			}

			int m = (this.data[i + 26] & 255) + 27;
			if (l < m) {
				return 0;
			}

			for (int n = 0; n < (this.data[i + 26] & 255); n++) {
				this.bodybytes = this.bodybytes + (this.data[i + 27 + n] & 255);
			}

			this.headerbytes = m;
		}

		if (this.bodybytes + this.headerbytes > l) {
			return 0;
		}

		synchronized (this.chksum) {
			System.arraycopy(this.data, i + 22, this.chksum, 0, 4);
			this.data[i + 22] = 0;
			this.data[i + 23] = 0;
			this.data[i + 24] = 0;
			this.data[i + 25] = 0;
			Page page9 = this.pageseek;
			page9.header_base = this.data;
			page9.header = i;
			page9.header_len = this.headerbytes;
			page9.body_base = this.data;
			page9.body = i + this.headerbytes;
			page9.body_len = this.bodybytes;
			page9.checksum();
			if (this.chksum[0] != this.data[i + 22] || this.chksum[1] != this.data[i + 23] || this.chksum[2] != this.data[i + 24] || this.chksum[3] != this.data[i + 25]
				)
			 {
				System.arraycopy(this.chksum, 0, this.data, i + 22, 4);
				this.headerbytes = 0;
				this.bodybytes = 0;
				int k = 0;

				for (int p = 0; p < l - 1; p++) {
					if (this.data[i + 1 + p] == 79) {
						k = i + 1 + p;
						break;
					}
				}

				if (k == 0) {
					k = this.fill;
				}

				this.returned = k;
				return -(k - i);
			}
		}

		i = this.returned;
		if (page != null) {
			page.header_base = this.data;
			page.header = i;
			page.header_len = this.headerbytes;
			page.body_base = this.data;
			page.body = i + this.headerbytes;
			page.body_len = this.bodybytes;
		}

		this.unsynced = 0;
		this.returned = this.returned + (l = this.headerbytes + this.bodybytes);
		this.headerbytes = 0;
		this.bodybytes = 0;
		return l;
	}

	public int pageout(Page page) {
		do {
			int i = this.pageseek(page);
			if (i > 0) {
				return 1;
			}

			if (i == 0) {
				return 0;
			}
		} while (this.unsynced != 0);

		this.unsynced = 1;
		return -1;
	}

	public int reset() {
		this.fill = 0;
		this.returned = 0;
		this.unsynced = 0;
		this.headerbytes = 0;
		this.bodybytes = 0;
		return 0;
	}

	public void init() {
	}

	public int getDataOffset() {
		return this.returned;
	}

	public int getBufferOffset() {
		return this.fill;
	}
}
