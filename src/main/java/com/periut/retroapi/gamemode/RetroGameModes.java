package com.periut.retroapi.gamemode;

import com.periut.retroapi.commands.builtin.NoclipCommand;
import com.periut.retroapi.storage.RetroData;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;

import java.util.HashMap;
import java.util.Map;

/**
 * Who is in which game mode, and who is currently flying.
 *
 * <p>The mode is <b>permanent player data</b>: stored per player in the world save, it survives
 * death, dimension changes and reconnects. Flight is <b>one-life</b> data: it survives a rejoin, but
 * a death clears it.
 *
 * <p>On a client connected to a server both come from the server, which sends every player's mode so
 * the client knows what to render (a spectator is invisible) and how its own player moves.
 */
public final class RetroGameModes {
    private RetroGameModes() {
    }

    /** Key inside the permanent player data. */
    private static final String KEY = "retroapi:gamemode";

    /** Key inside the ONE-LIFE player data: flight survives a rejoin, not a death. */
    private static final String KEY_FLYING = "retroapi:flying";

    /** Key inside the PERMANENT player data: modern's {@code Abilities.mayfly}. See {@link #mayFly}. */
    private static final String KEY_MAY_FLY = "retroapi:mayFly";

    /** Server-sent modes on a client. Null when this game owns its world. */
    private static Map<String, RetroGameMode> remote;

    /** In-memory copy of who is airborne, filled from the world's life data on first ask. */
    private static final Map<String, Boolean> FLYING = new HashMap<>();

    /** Server-sent "may fly" on a client, alongside {@link #remote}. */
    private static Map<String, Boolean> remoteMayFly;

    public static RetroGameMode get(final PlayerEntity player) {
        return player == null ? RetroGameMode.SURVIVAL : get(player.name);
    }

    public static RetroGameMode get(final String playerName) {
        if (playerName == null) {
            return RetroGameMode.SURVIVAL;
        }
        if (remote != null) {
            return remote.getOrDefault(playerName, RetroGameMode.SURVIVAL);
        }
        final String stored = RetroData.player(playerName).getString(KEY);
        final RetroGameMode mode = RetroGameMode.byName(stored);
        return mode == null ? RetroGameMode.SURVIVAL : mode;
    }

    public static boolean is(final PlayerEntity player, final RetroGameMode mode) {
        return get(player) == mode;
    }

    /**
     * Changes a player's mode and tells every client about it. Also resets the flight PERMISSION to
     * the mode's default, which lands a player whose new mode does not fly.
     */
    public static void set(final String playerName, final RetroGameMode mode) {
        RetroData.player(playerName).putString(KEY, mode.getName());

        RetroData.player(playerName).putBoolean(KEY_MAY_FLY, mode.allowsFlightByDefault());
        if (!mode.allowsFlightByDefault()) {
            FLYING.remove(playerName);
            RetroData.life(playerName).putBoolean(KEY_FLYING, false);
        }

        if (mode == RetroGameMode.SPECTATOR) {
            FLYING.put(playerName, true);
        } else {
            // The scroll-wheel throttle belongs to spectator; leaving it puts the speed back to 1x.
            NoclipCommand.resetSpeed(playerName);
        }

        if (isServer()) {
            GameModeSync.broadcast(playerName, mode);
        }
        // The client's own physics holds it up, so it must hear the flight change too, not just the mode.
        notifyFlight(playerName);
    }

    // --- flight -----------------------------------------------------------------------------------

    /**
     * Whether this player may fly at all - modern's {@code mayfly}. Permanent data, changed by
     * {@code /fly} and reset to the mode's default on a mode change. A spectator always may.
     */
    public static boolean mayFly(final String playerName) {
        if (playerName == null) {
            return false;
        }
        if (get(playerName) == RetroGameMode.SPECTATOR) {
            return true;
        }
        if (remoteMayFly != null) {
            return Boolean.TRUE.equals(remoteMayFly.get(playerName));
        }

        // Absent means the mode's own default, so a world or player that predates /fly is unchanged.
        final NbtCompound data = RetroData.player(playerName);
        return data.contains(KEY_MAY_FLY)
            ? data.getBoolean(KEY_MAY_FLY)
            : get(playerName).allowsFlightByDefault();
    }

    public static boolean mayFly(final PlayerEntity player) {
        return player != null && mayFly(player.name);
    }

    /** {@code /fly}: hands the permission out or takes it back, and lands them if it is taken back. */
    public static void setMayFly(final String playerName, final boolean mayFly) {
        RetroData.player(playerName).putBoolean(KEY_MAY_FLY, mayFly);
        if (!mayFly) {
            FLYING.remove(playerName);
            RetroData.life(playerName).putBoolean(KEY_FLYING, false);
        }
        notifyFlight(playerName);
    }

    /**
     * Tells a player's client about their flight state, on a server.
     *
     * <p>Behind the environment check because GameModeSync names ServerPlayerEntity, which a client
     * cannot load: the reference must only be reached on a real server. Doing it here keeps common
     * callers such as {@code /fly} from ever mentioning that class.
     */
    private static void notifyFlight(final String playerName) {
        if (isServer()) {
            GameModeSync.sendFlight(playerName);
        }
    }

    /** Debug ({@code -Dretroapi.flightbench.log=true}): a server logs every flight change. */
    private static final boolean DEBUG_LOG = Boolean.getBoolean("retroapi.flightbench.log");

    private static boolean isServer() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER;
    }

    /** A client being told both halves of its own flight state. */
    public static void applyFlightFromServer(final String playerName, final boolean mayFly, final boolean flying) {
        if (remoteMayFly == null) {
            remoteMayFly = new HashMap<>();
        }
        remoteMayFly.put(playerName, mayFly);
        FLYING.put(playerName, flying);
    }

    /** A spectator always flies; a creative player flies when they have turned it on. */
    public static boolean isFlying(final String playerName) {
        if (get(playerName) == RetroGameMode.SPECTATOR) {
            return true;
        }
        if (!mayFly(playerName)) {
            return false;
        }

        final Boolean known = FLYING.get(playerName);
        if (known != null) {
            return known;
        }
        if (remote != null) {
            return false;   // a client asks the server, not its own copy of the world
        }

        // Nothing in memory: this is a rejoin, so read what the player was doing when they left.
        final boolean stored = RetroData.life(playerName).getBoolean(KEY_FLYING);
        FLYING.put(playerName, stored);
        return stored;
    }

    public static void setFlying(final String playerName, final boolean flying) {
        if (!mayFly(playerName)) {
            return;
        }
        final Boolean before = FLYING.put(playerName, flying);
        if (DEBUG_LOG && isServer() && !Boolean.valueOf(flying).equals(before)) {
            com.periut.retroapi.RetroAPI.LOGGER.info("[FBENCH-S] " + playerName + " flying=" + flying);
        }
        notifyFlight(playerName);
        if (remote == null) {
            // Whoever owns the world persists it - as LIFE data, so it survives a rejoin but not a death.
            RetroData.life(playerName).putBoolean(KEY_FLYING, flying);
        }
    }

    public static boolean toggleFlying(final String playerName) {
        setFlying(playerName, !isFlying(playerName));
        return isFlying(playerName);
    }

    // --- client sync --------------------------------------------------------------------------------

    public static void applyFromServer(final Map<String, RetroGameMode> modes) {
        remote = new HashMap<>(modes);
    }

    public static void applyFromServer(final String playerName, final RetroGameMode mode) {
        if (remote == null) {
            remote = new HashMap<>();
        }
        final RetroGameMode previous = remote.put(playerName, mode);

        // A non-flying mode drops the cached wings at once rather than waiting for the flight packet a
        // tick behind it; if /fly says otherwise, that packet puts them straight back.
        if (previous != mode && !mode.allowsFlightByDefault()) {
            FLYING.remove(playerName);
            if (remoteMayFly != null) {
                remoteMayFly.remove(playerName);
            }
        }
    }

    /** Leaving a server: this game's own world data is the truth again. */
    public static void clearRemote() {
        remote = null;
        remoteMayFly = null;
        FLYING.clear();
    }

    public static Map<String, RetroGameMode> snapshot(final Iterable<String> playerNames) {
        final Map<String, RetroGameMode> modes = new HashMap<>();
        for (final String name : playerNames) {
            modes.put(name, get(name));
        }
        return modes;
    }
}
