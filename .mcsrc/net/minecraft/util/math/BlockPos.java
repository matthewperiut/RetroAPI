package net.minecraft.util.math;

public class BlockPos {
	public final int x;
	public final int y;
	public final int z;

	public BlockPos(int x, int y, int z) {
		this.x = x;
		this.y = y;
		this.z = z;
	}

	@Override
	public boolean equals(Object o) {
		if (!(o instanceof BlockPos)) {
			return false;
		}

		BlockPos blockPos = (BlockPos)o;
		return blockPos.x == this.x && blockPos.y == this.y && blockPos.z == this.z;
	}

	@Override
	public int hashCode() {
		return this.x * 8976890 + this.y * 981131 + this.z;
	}
}
