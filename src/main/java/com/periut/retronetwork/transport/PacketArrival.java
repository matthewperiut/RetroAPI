package com.periut.retronetwork.transport;

/** Duck interface on {@link net.minecraft.network.packet.Packet}: when the reader thread parsed it (nanoTime, 0 = not stamped). */
public interface PacketArrival {
	long retronetwork$arrived();

	void retronetwork$setArrived(long nanos);
}
