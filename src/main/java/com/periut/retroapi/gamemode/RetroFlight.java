package com.periut.retroapi.gamemode;

import com.periut.retroapi.commands.builtin.NoclipCommand;
import net.minecraft.entity.player.PlayerEntity;

/**
 * The single answer to "is this player flying, and does the world stop them".
 *
 * <p>{@code /noclip}, creative flight and spectator all put a player in the air and differ only in
 * whether terrain is solid and where the throttle comes from. Everything downstream - the movement
 * override, the suffocation check, the server's rubber-band correction, the scroll wheel - asks here
 * rather than about a mode, so the physics exists once.
 */
public final class RetroFlight {
    private RetroFlight() {
    }

    /** True when RetroAPI, not beta, is driving this player's movement. */
    public static boolean isFlying(final PlayerEntity player) {
        return player != null && isFlying(player.name);
    }

    public static boolean isFlying(final String playerName) {
        return NoclipCommand.isActive(playerName) || RetroGameModes.isFlying(playerName);
    }

    /**
     * True when terrain is not solid for this player. Creative flight stops at walls exactly as it
     * does in modern; {@code /noclip} and spectator go straight through them.
     */
    public static boolean ignoresBlocks(final PlayerEntity player) {
        return player != null && ignoresBlocks(player.name);
    }

    public static boolean ignoresBlocks(final String playerName) {
        return NoclipCommand.isActive(playerName)
            || RetroGameModes.get(playerName) == RetroGameMode.SPECTATOR;
    }

    /**
     * The scroll-wheel throttle. Only spectator and {@code /noclip} have one; creative flight is a
     * fixed speed as in modern, so a speed wound up while spectating does not carry into creative.
     */
    public static double speed(final String playerName) {
        return ignoresBlocks(playerName) ? NoclipCommand.speed(playerName) : 1.0;
    }
}
