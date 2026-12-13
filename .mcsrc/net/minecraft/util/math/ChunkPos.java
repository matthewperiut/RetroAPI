package net.minecraft.util.math;

public class ChunkPos {
	public final int x;
	public final int z;

	public ChunkPos(int x, int z) {
		this.x = x;
		this.z = z;
	}

	public static int hashCode(int x, int z) {
		return (x < 0 ? Integer.MIN_VALUE : 0) | (x & 32767) << 16 | (z < 0 ? 32768 : 0) | z & 32767;
	}

	@Override
	public int hashCode() {
		return hashCode(this.x, this.z);
	}

	@Override
	public boolean equals(Object o) {
		ChunkPos chunkPos = (ChunkPos)o;
		return chunkPos.x == this.x && chunkPos.z == this.z;
	}
}
