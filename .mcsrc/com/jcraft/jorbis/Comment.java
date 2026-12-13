package com.jcraft.jorbis;

import com.jcraft.jogg.Buffer;
import com.jcraft.jogg.Packet;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Comment {
	private static byte[] _vorbis = "vorbis".getBytes();
	private static byte[] _vendor = "Xiphophorus libVorbis I 20000508".getBytes();
	private static final int OV_EIMPL = -130;
	public byte[][] user_comments;
	public int[] comment_lengths;
	public int comments;
	public byte[] vendor;

	public void init() {
		this.user_comments = (byte[][])null;
		this.comments = 0;
		this.vendor = null;
	}

	public void add(String string) {
		this.add(string.getBytes());
	}

	private void add(byte[] bs) {
		byte[][] bs2 = new byte[this.comments + 2][];
		if (this.user_comments != null) {
			System.arraycopy(this.user_comments, 0, bs2, 0, this.comments);
		}

		this.user_comments = bs2;
		int[] is = new int[this.comments + 2];
		if (this.comment_lengths != null) {
			System.arraycopy(this.comment_lengths, 0, is, 0, this.comments);
		}

		this.comment_lengths = is;
		byte[] cs = new byte[bs.length + 1];
		System.arraycopy(bs, 0, cs, 0, bs.length);
		this.user_comments[this.comments] = cs;
		this.comment_lengths[this.comments] = bs.length;
		this.comments++;
		this.user_comments[this.comments] = null;
	}

	public void add_tag(String string, String string2) {
		if (string2 == null) {
			string2 = "";
		}

		this.add(string + "=" + string2);
	}

	static boolean tagcompare(byte[] bs, byte[] cs, int i) {
		for (int i3 = 0; i3 < i; i3++) {
			int j = bs[i3];
			int k = cs[i3];
			if (90 >= j && j >= 65) {
				j = (byte)(j - 65 + 97);
			}

			if (90 >= k && k >= 65) {
				k = (byte)(k - 65 + 97);
			}

			if (j != k) {
				return false;
			}
		}

		return true;
	}

	public String query(String string) {
		return this.query(string, 0);
	}

	public String query(String string, int i) {
		int i3 = this.query(string.getBytes(), i);
		if (i3 == -1) {
			return null;
		}

		byte[] bs = this.user_comments[i3];

		for (int j = 0; j < this.comment_lengths[i3]; j++) {
			if (bs[j] == 61) {
				return new String(bs, j + 1, this.comment_lengths[i3] - (j + 1));
			}
		}

		return null;
	}

	private int query(byte[] bs, int i) {
		int i3 = 0;
		int j = 0;
		int k = bs.length + 1;
		byte[] bs6 = new byte[k];
		System.arraycopy(bs, 0, bs6, 0, bs.length);
		bs6[bs.length] = 61;

		for (int var7 = 0; var7 < this.comments; var7++) {
			if (tagcompare(this.user_comments[var7], bs6, k)) {
				if (i == j) {
					return var7;
				}

				j++;
			}
		}

		return -1;
	}

	int unpack(Buffer buffer) {
		int i = buffer.read(32);
		if (i < 0) {
			this.clear();
			return -1;
		}

		this.vendor = new byte[i + 1];
		buffer.read(this.vendor, i);
		this.comments = buffer.read(32);
		if (this.comments < 0) {
			this.clear();
			return -1;
		}

		this.user_comments = new byte[this.comments + 1][];
		this.comment_lengths = new int[this.comments + 1];

		for (int j = 0; j < this.comments; j++) {
			int k = buffer.read(32);
			if (k < 0) {
				this.clear();
				return -1;
			}

			this.comment_lengths[j] = k;
			this.user_comments[j] = new byte[k + 1];
			buffer.read(this.user_comments[j], k);
		}

		if (buffer.read(1) != 1) {
			this.clear();
			return -1;
		} else {
			return 0;
		}
	}

	int pack(Buffer buffer) {
		buffer.write(3, 8);
		buffer.write(_vorbis);
		buffer.write(_vendor.length, 32);
		buffer.write(_vendor);
		buffer.write(this.comments, 32);
		if (this.comments != 0) {
			for (int i = 0; i < this.comments; i++) {
				if (this.user_comments[i] != null) {
					buffer.write(this.comment_lengths[i], 32);
					buffer.write(this.user_comments[i]);
				} else {
					buffer.write(0, 32);
				}
			}
		}

		buffer.write(1, 1);
		return 0;
	}

	public int header_out(Packet packet) {
		Buffer buffer = new Buffer();
		buffer.writeinit();
		if (this.pack(buffer) != 0) {
			return -130;
		}

		packet.packet_base = new byte[buffer.bytes()];
		packet.packet = 0;
		packet.bytes = buffer.bytes();
		System.arraycopy(buffer.buffer(), 0, packet.packet_base, 0, packet.bytes);
		packet.b_o_s = 0;
		packet.e_o_s = 0;
		packet.granulepos = 0L;
		return 0;
	}

	void clear() {
		for (int i = 0; i < this.comments; i++) {
			this.user_comments[i] = null;
		}

		this.user_comments = (byte[][])null;
		this.vendor = null;
	}

	public String getVendor() {
		return new String(this.vendor, 0, this.vendor.length - 1);
	}

	public String getComment(int i) {
		return this.comments <= i ? null : new String(this.user_comments[i], 0, this.user_comments[i].length - 1);
	}

	@Override
	public String toString() {
		String string = "Vendor: " + new String(this.vendor, 0, this.vendor.length - 1);

		for (int i = 0; i < this.comments; i++) {
			string = string + "\nComment: " + new String(this.user_comments[i], 0, this.user_comments[i].length - 1);
		}

		return string + "\n";
	}
}
