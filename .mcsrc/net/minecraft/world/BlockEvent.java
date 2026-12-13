package net.minecraft.world;

public class BlockEvent implements Comparable<BlockEvent> {
	private static long counter = 0L;
	public int x;
	public int y;
	public int z;
	public int blockId;
	public long ticks;
	private long globalId = counter++;

	public BlockEvent(int x, int y, int z, int blockId) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.blockId = blockId;
	}

	@Override
	public boolean equals(Object other) {
		if (!(other instanceof BlockEvent)) {
			return false;
		}

		BlockEvent blockEvent = (BlockEvent)other;
		return this.x == blockEvent.x && this.y == blockEvent.y && this.z == blockEvent.z && this.blockId == blockEvent.blockId;
	}

	@Override
	public int hashCode() {
		return (this.x * 128 * 1024 + this.z * 128 + this.y) * 256 + this.blockId;
	}

	public BlockEvent get(long ticks) {
		this.ticks = ticks;
		return this;
	}

	public int compareTo(BlockEvent blockEvent) {
		if (this.ticks < blockEvent.ticks) {
			return -1;
		} else if (this.ticks > blockEvent.ticks) {
			return 1;
		} else if (this.globalId < blockEvent.globalId) {
			return -1;
		} else {
			return this.globalId > blockEvent.globalId ? 1 : 0;
		}
	}
}
