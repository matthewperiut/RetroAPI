package com.periut.retronetwork.transport;

import com.periut.retronetwork.NetConfig;

import net.minecraft.network.packet.Packet;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.impl.access.CustomPayloadPacketAccess;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Answer Pings Off-Thread": custom payload channels whose listeners touch no world state, handled on the
 * connection's reader thread the moment they are parsed instead of queued for the main thread.
 *
 * <p>Measured on localhost before this: a ping/probe sat 35-70 ms (median) in the client's read queue waiting
 * for the render loop (a frame at 12-20 fps), plus ~1 ms on the server waiting for the next run-loop wake-up.
 * That was the whole "ping". Answered here, the round trip is the wire plus two writer wake-ups.
 *
 * <p>A listener on a channel registered here runs on a reader thread, concurrently with the main thread: it may
 * only read thread-safe data (volatiles, concurrent maps) and send packets ({@code Connection.sendPacket} is
 * synchronized). OSL's own off-thread path for custom payloads never fires in this pack, so it is done here.
 */
public final class OffThreadChannels {
	private OffThreadChannels() {}

	private static final Set<NamespacedIdentifier> CHANNELS = ConcurrentHashMap.newKeySet();

	/** Mark a channel's listener (on either side) as safe to run on the reader thread. */
	public static NamespacedIdentifier register(NamespacedIdentifier channel) {
		CHANNELS.add(channel);
		return channel;
	}

	/** True when this received packet is to be applied on the reader thread. */
	public static boolean offThread(Packet packet) {
		return packet instanceof CustomPayloadPacketAccess p && !Boolean.FALSE.equals(NetConfig.TRANSPORT.offThreadPings)
			&& CHANNELS.contains(p.osl$networking$getChannel());
	}
}
