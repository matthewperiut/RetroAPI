package com.periut.retroapi.gamemode;

import com.periut.retroapi.network.RetroAPINetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Server-only half of game-mode sync, in its own class so a client environment never loads
 * {@code ServerPlayerEntity} (mirrors {@code GameRuleSync}).
 *
 * <p>Every client is told about every player, not just itself: rendering a spectator as invisible is
 * a decision each client makes about somebody else.
 */
public final class GameModeSync {
    private GameModeSync() {
    }

    /** Everything, for a player who just joined - and that player's arrival, for everyone else. */
    public static void sendAll(final ServerPlayerEntity player) {
        final MinecraftServer server = server();
        if (server == null) {
            return;
        }

        final List<String> names = new ArrayList<>();
        for (final Object candidate : server.playerManager.players) {
            if (candidate instanceof ServerPlayerEntity online) {
                names.add(online.name);
            }
        }

        // A new connection: whether it reports its own flight is learnt from its first message.
        FlightAuthority.forget(player.name);

        final Map<String, RetroGameMode> modes = RetroGameModes.snapshot(names);
        ServerPlayNetworking.send(player, RetroAPINetworking.GAMEMODE_CHANNEL, buffer -> {
            buffer.writeVarInt(modes.size());
            for (final Map.Entry<String, RetroGameMode> entry : modes.entrySet()) {
                buffer.writeString(entry.getKey());
                buffer.writeVarInt(entry.getValue().getId());
            }
        });

        // And tell everyone else what mode the newcomer is in, so they render correctly from the start.
        broadcast(player.name, RetroGameModes.get(player.name));

        // The player's own client keeps them in the air, so it is told the flight state the server has
        // been holding - after the modes, since it refuses flight for a player it believes in survival.
        sendFlight(player);
    }

    /** Tells one player their own flight state; it drives only their physics, so nobody else needs it. */
    public static void sendFlight(final ServerPlayerEntity player) {
        if (player == null || !ServerPlayNetworking.isPlayReady(player, RetroAPINetworking.FLIGHT_CHANNEL)) {
            return;
        }
        final boolean mayFly = RetroGameModes.mayFly(player.name);
        final boolean flying = RetroGameModes.isFlying(player.name);
        final int ack = FlightAuthority.lastSeq(player.name);
        ServerPlayNetworking.send(player, RetroAPINetworking.FLIGHT_CHANNEL, buffer -> {
            buffer.writeBoolean(mayFly);
            buffer.writeBoolean(flying);
            // The last client change this answers (see FlightPrediction). Trailing: older clients stop reading before it.
            buffer.writeVarInt(ack);
        });
    }

    /**
     * A client's explicit flight state ({@link FlightPrediction}). Accepted when the player may fly, and
     * always answered, so the client learns what the server decided and which change that answers.
     */
    public static void onClientFlight(final ServerPlayerEntity player, final int seq, final boolean flying) {
        FlightAuthority.received(player.name, seq);
        if (RetroGameModes.mayFly(player.name)) {
            RetroGameModes.setFlying(player.name, flying);   // answers through notifyFlight
        } else {
            sendFlight(player);
        }
    }

    /** By name, for callers in common code that only have one - see RetroGameModes.notifyFlight. */
    public static void sendFlight(final String playerName) {
        final MinecraftServer server = server();
        if (server == null || playerName == null) {
            return;
        }
        for (final Object candidate : server.playerManager.players) {
            if (candidate instanceof ServerPlayerEntity online && playerName.equals(online.name)) {
                sendFlight(online);
                return;
            }
        }
    }

    static void broadcast(final String playerName, final RetroGameMode mode) {
        final MinecraftServer server = server();
        if (server == null) {
            return;
        }

        for (final Object candidate : server.playerManager.players) {
            if (candidate instanceof ServerPlayerEntity online
                && ServerPlayNetworking.isPlayReady(online, RetroAPINetworking.GAMEMODE_CHANNEL)) {
                ServerPlayNetworking.send(online, RetroAPINetworking.GAMEMODE_CHANNEL, buffer -> {
                    buffer.writeVarInt(1);
                    buffer.writeString(playerName);
                    buffer.writeVarInt(mode.getId());
                });
            }
        }
    }

    private static MinecraftServer server() {
        final Object game = FabricLoader.getInstance().getGameInstance();
        return game instanceof MinecraftServer server && server.playerManager != null ? server : null;
    }
}
