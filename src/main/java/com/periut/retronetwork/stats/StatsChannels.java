package com.periut.retronetwork.stats;

import com.periut.retronetwork.transport.OffThreadChannels;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.ChannelIdentifiers;
import net.ornithemc.osl.networking.api.ChannelRegistry;

/**
 * The lag display channels. As with prediction, OSL marks a channel ready only once the other end registered a
 * listener for it, so {@code ClientPlayNetworking.isPlayReady(PING)} IS the negotiation: false against a
 * vanilla, CraftBukkit or standalone-RetroAPI server, where the display then stays hidden and nothing is sent.
 *
 * <ul>
 * <li>{@link #PING} c2s: {@code long clientNanos}, sent about once a second while the F3 screen is up.</li>
 * <li>{@link #PONG} s2c: {@code long clientNanos} (echoed), {@code float avgMspt}, {@code float maxMspt},
 *     {@code float tps} (the server's last 20 ticks), then {@code float responseAvgMs}, {@code float responseMaxMs}:
 *     how long this player's packets waited for the server's main thread since the previous ping (-1: none).
 *     Both directions are handled on the reader threads ({@link OffThreadChannels}), so the round trip is the
 *     network's, like modern's keep-alive; the main thread's share is the separate response time.</li>
 * </ul>
 */
public final class StatsChannels {

	private StatsChannels() {}

	public static final NamespacedIdentifier PING = OffThreadChannels.register(
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "stats_ping"), false, true));
	public static final NamespacedIdentifier PONG = OffThreadChannels.register(
		ChannelRegistry.register(ChannelIdentifiers.from("retronetwork", "stats_pong"), true, false));

	/** Force class init (channel registration) from the common entrypoint. */
	public static void init() {}
}
