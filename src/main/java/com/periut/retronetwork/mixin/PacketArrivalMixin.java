package com.periut.retronetwork.mixin;

import com.periut.retronetwork.transport.PacketArrival;

import net.minecraft.network.packet.Packet;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Receive time of a packet, stamped by the reader thread, for the server response time ({@code ResponseTimes}). */
@Mixin(Packet.class)
public abstract class PacketArrivalMixin implements PacketArrival {

	@Unique private long retronetwork$arrived;

	@Override
	public long retronetwork$arrived() {
		return this.retronetwork$arrived;
	}

	@Override
	public void retronetwork$setArrived(long nanos) {
		this.retronetwork$arrived = nanos;
	}
}
