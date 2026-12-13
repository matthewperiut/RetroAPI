package com.periut.retronetwork.playerlist;

import com.periut.retronetwork.transport.OffThreadChannels;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.ChannelIdentifiers;
import net.ornithemc.osl.networking.api.ChannelRegistry;

/**
 * The Tab player list channels. OSL marks a channel ready only once the other end registered a listener for it,
 * so {@code ClientPlayNetworking.isPlayReady(ECHO)} IS the negotiation: false on a vanilla, CraftBukkit or
 * standalone-RetroAPI server, where the list never shows and nothing is sent.
 *
 * <ul>
 * <li>{@link #PROBE} s2c: {@code long serverNanos}, sent about every 2 s; the client answers at once, from its
 *     reader thread ({@link OffThreadChannels}), and the server times the echo on its reader thread too.</li>
 * <li>{@link #ECHO} c2s: {@code long serverNanos} (echoed). The server times the round trip, so the ping in
 *     the list is measured server side and is not something a client can claim.</li>
 * <li>{@link #LIST} s2c: {@code float avgMspt}, {@code float tps}, {@code int count}, then per player
 *     {@code UTF name}, {@code short pingMs} (-1 while not measured yet). Sent about every 2 s and when a
 *     player joins, leaves or becomes ready.</li>
 * </ul>
 */
public final class PlayerListChannels {

	private PlayerListChannels() {}

	public static final NamespacedIdentifier PROBE = OffThreadChannels.register(
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "list_probe"), true, false));
	public static final NamespacedIdentifier ECHO = OffThreadChannels.register(
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "list_echo"), false, true));
	public static final NamespacedIdentifier LIST =
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "list_players"), true, false);

	/** Force class init (channel registration) from the common entrypoint. */
	public static void init() {}
}
