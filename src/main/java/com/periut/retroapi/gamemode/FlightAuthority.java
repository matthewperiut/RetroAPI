package com.periut.retroapi.gamemode;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side record of whose client decides their own flight state (see {@link FlightPrediction}), and
 * the last change each of those clients sent.
 *
 * <p>Such a client reports touching down itself, from the physics that actually moved it. The server's
 * own replay of the player's tick runs on stale, packet-delayed positions, so it must not land them on its
 * own: at high ping that landed a player who had just taken off, and the reply grounded them a round trip
 * later. Common code because the movement mixin asks it on both sides; only a dedicated server fills it.
 */
public final class FlightAuthority {
    private FlightAuthority() {
    }

    private static final Map<String, Integer> LAST_SEQ = new ConcurrentHashMap<>();

    /** True when this player's client reports its own landings, so the server leaves them alone. */
    public static boolean clientDecides(final String playerName) {
        return playerName != null && LAST_SEQ.containsKey(playerName);
    }

    /** The last change the client sent, echoed back so it can tell a stale answer from a current one. */
    public static int lastSeq(final String playerName) {
        return playerName == null ? 0 : LAST_SEQ.getOrDefault(playerName, 0);
    }

    static void received(final String playerName, final int seq) {
        LAST_SEQ.put(playerName, seq);
    }

    /** A (re)joining player: a new connection, maybe an older client, so nothing is assumed. */
    static void forget(final String playerName) {
        if (playerName != null) {
            LAST_SEQ.remove(playerName);
        }
    }
}
