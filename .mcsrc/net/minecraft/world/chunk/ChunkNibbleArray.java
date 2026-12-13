package net.minecraft.world.chunk;

public class ChunkNibbleArray {
	public final byte[] bytes;

	public ChunkNibbleArray(int size) {
		this.bytes = new byte[size >> 1];
	}

	public ChunkNibbleArray(byte[] bytes) {
		this.bytes = bytes;
	}

	public int get(int x, int y, int z) {
		int i = x << 11 | z << 7 | y;
		int j = i >> 1;
		int k = i & 1;
		return k == 0 ? this.bytes[j] & 15 : this.bytes[j] >> 4 & 15;
	}

	public void set(int x, int y, int z, int value) {
		int i = x << 11 | z << 7 | y;
		int j = i >> 1;
		int k = i & 1;
		if (k == 0) {
			this.bytes[j] = (byte)(this.bytes[j] & 240 | value & 15);
		} else {
			this.bytes[j] = (byte)(this.bytes[j] & 15 | (value & 15) << 4);
		}
	}

	public boolean isArrayInitialized() {
		return this.bytes != null;
	}
}
