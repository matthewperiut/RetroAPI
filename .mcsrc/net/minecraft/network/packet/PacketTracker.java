package net.minecraft.network.packet;

class PacketTracker {
	private int count;
	private long size;

	private PacketTracker() {
	}

	public void update(int size) {
		this.count++;
		this.size += size;
	}
}
