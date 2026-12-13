package com.periut.retronetwork;

import com.periut.retroapi.entrypoint.RetroModInitializer;
import com.periut.retronetwork.debug.NetTrace;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * RetroNetwork: Beta's netcode, made prompt. Bundled with RetroAPI like RetroTweaks and dropped from the
 * {@code -Pstandalone} jar the same way (its sources, {@code retronetwork.mixins.json} and its entrypoints).
 *
 * <p>Layout, for anyone extending it:
 * <ul>
 * <li>{@code transport/} - writer wake-up, packet draining, simulated latency (both sides, no protocol change);</li>
 * <li>{@code mixin/} - the hooks: {@code ConnectionMixin} (send/write/read/apply), {@code server/} (drain between
 *     ticks, item tracking interval), {@code client/} (drain every frame, timing hooks);</li>
 * <li>{@code debug/} - the {@code [RNET]} stage log and the scripted benchmark client;</li>
 * <li>client prediction (block break, item drop, hit feedback, interpolation) belongs in its own
 *     {@code predict/} package; anything it adds to the wire must be negotiated through
 *     {@link com.periut.retroapi.network.RetroWire} so vanilla peers keep working.</li>
 * </ul>
 */
public final class RetroNetwork implements RetroModInitializer {

	public static final String MOD_ID = "retronetwork";
	public static final Logger LOGGER = LogManager.getLogger("RetroNetwork");

	@Override
	public void initRetro() {
		NetTrace.refresh();
		com.periut.retronetwork.stats.StatsChannels.init();
		com.periut.retronetwork.playerlist.PlayerListChannels.init();
	}
}
