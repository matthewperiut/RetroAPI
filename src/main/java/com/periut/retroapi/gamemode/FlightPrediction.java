package com.periut.retroapi.gamemode;

import com.periut.retroapi.network.RetroAPINetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

/**
 * The client's side of flight on a server: the client decides, the server agrees.
 *
 * <p>Whether a player is flying is decided where the input is: the double-tap is timed on the client
 * and touching down is seen by the client's own physics, so both change the local state at once and
 * are sent as an explicit "I am now flying / not flying" with a sequence number. The server accepts it
 * when the player may fly and answers with its state and the last sequence number it has seen.
 *
 * <p>An answer older than the client's latest change (its sequence number is behind) is a reply to a
 * request the client has since overtaken, so its flying half is ignored; the reply to the latest change
 * follows it. Its may-fly half always applies, so a server that takes flight away (a mode change,
 * {@code /fly off}) still wins straight away.
 *
 * <p>Against a server that does not send sequence numbers (an older RetroAPI) this falls back to the old
 * toggle request, and touching down is left to that server.
 *
 * <p>Client-only: referenced from {@link GameModeNetworking} and client mixins.
 */
public final class FlightPrediction {
    private FlightPrediction() {
    }

    /** The sequence number of the latest change this client sent. */
    private static int sentSeq;
    /** The server sends sequence numbers, so it takes explicit states and leaves landings to us. */
    private static boolean sequencedServer;
    /** The flight state the server was last told or agreed to; null until the server's first word. */
    private static Boolean reported;

    /** Double-tap: flip the local state now, and tell the server. */
    public static void toggle(final String playerName) {
        if (!ClientPlayNetworking.isPlayReady(RetroAPINetworking.FLIGHT_CHANNEL)) {
            RetroGameModes.toggleFlying(playerName);   // singleplayer: nobody to ask
            return;
        }
        if (!sequencedServer) {
            // An older server only knows "toggle".
            ClientPlayNetworking.send(RetroAPINetworking.FLIGHT_CHANNEL, buffer -> buffer.writeBoolean(true));
            RetroGameModes.toggleFlying(playerName);
            return;
        }
        RetroGameModes.setFlying(playerName, !RetroGameModes.isFlying(playerName));
        report(playerName);
    }

    /**
     * After the local player's movement tick: if its flight state changed without the server being told
     * (it touched down, or a mode change grounded it), say so.
     */
    public static void afterTick(final PlayerEntity player) {
        if (!sequencedServer || reported == null || player == null) {
            return;
        }
        if (RetroGameModes.isFlying(player.name) != reported) {
            report(player.name);
        }
    }

    /** The server's flight state for this player; {@code ack} is -1 from a server without sequence numbers. */
    public static void onServer(final String playerName, final boolean mayFly, final boolean flying, final int ack) {
        if (ack < 0) {
            RetroGameModes.applyFlightFromServer(playerName, mayFly, flying);
            return;
        }
        final boolean first = !sequencedServer;
        sequencedServer = true;
        if (ack < sentSeq) {
            // Stale: it answers a change the client has since overtaken. Keep the client's own state.
            RetroGameModes.applyFlightFromServer(playerName, mayFly, RetroGameModes.isFlying(playerName));
        } else {
            RetroGameModes.applyFlightFromServer(playerName, mayFly, flying);
        }
        reported = RetroGameModes.isFlying(playerName);
        if (first) {
            // Announce that this client reports its own landings, so the server stops judging them.
            report(playerName);
        }
    }

    /** Left the server: the next one starts from scratch. */
    public static void reset() {
        sentSeq = 0;
        sequencedServer = false;
        reported = null;
    }

    private static void report(final String playerName) {
        final boolean flying = RetroGameModes.isFlying(playerName);
        reported = flying;
        if (!ClientPlayNetworking.isPlayReady(RetroAPINetworking.FLIGHT_CHANNEL)) {
            return;
        }
        final int seq = ++sentSeq;
        ClientPlayNetworking.send(RetroAPINetworking.FLIGHT_CHANNEL, buffer -> {
            buffer.writeBoolean(true);   // what an older server reads as "toggle"; never sent to one
            buffer.writeVarInt(seq);
            buffer.writeBoolean(flying);
        });
    }
}
