package com.periut.retronetwork.transport;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Packets the per-frame / between-ticks drain must leave to {@code Connection.tick}.
 *
 * <p>StationAPI wraps the {@code packet.apply(handler)} call in {@code Connection.tick}: its own packets
 * ({@code ManagedPacket}, e.g. the flattened chunk and block packets) are applied to their registered handler
 * instead of the connection's, and a blocking one releases the reader thread afterwards. Applying one from the
 * drain would hand it the vanilla handler (a ClassCastException on the client's first chunk) and leave the
 * reader waiting. The drain stops at the first such packet, so it and everything after it go through the tick
 * in order.
 */
public final class TickOnlyPackets {
	private TickOnlyPackets() {}

	private static final Class<?> STATIONAPI_MANAGED = find("stationapi", "net.modificationstation.stationapi.api.network.packet.ManagedPacket");

	/** True when the drain must stop before this packet. */
	public static boolean tickOnly(Object packet) {
		return STATIONAPI_MANAGED != null && STATIONAPI_MANAGED.isInstance(packet);
	}

	private static Class<?> find(String mod, String name) {
		if (!FabricLoader.getInstance().isModLoaded(mod)) return null;
		try {
			return Class.forName(name, false, TickOnlyPackets.class.getClassLoader());
		} catch (ClassNotFoundException e) {
			return null;
		}
	}
}
