package com.periut.retroapi.sound.sync;

import net.minecraft.entity.player.PlayerEntity;

/**
 * Server-authoritative keyed sounds, addressed by player. Call from server-side game logic (a world whose
 * {@code isRemote} is false): on a dedicated server, or the singleplayer world, which is the same process
 * as the client. Calls made with a multiplayer client's player (remote world) are ignored, so shared
 * logic can call this unconditionally.
 *
 * <pre>{@code
 * RetroSoundAuthority.start(player, SoundState.loop("matmos:rain", "matmos:rain", x, y, z, 0.6F, 1.0F), 40);
 * RetroSoundAuthority.setVolume(player, "matmos:rain", 0.2F, 60);
 * RetroSoundAuthority.stop(player, "matmos:rain", 40);
 * }</pre>
 *
 * See {@link SoundAuthority} for the table/transport details and {@link ClientSoundSync} for how the
 * client reconciles its own predictions with these decisions.
 */
public final class RetroSoundAuthority {
	private RetroSoundAuthority() {
	}

	private static boolean usable(PlayerEntity player) {
		return player != null && player.name != null && (player.world == null || !player.world.isRemote)
			&& SoundAuthority.isActive();
	}

	/** Starts (or replaces) a keyed sound for this player. One-shots are sent but not kept in the table. */
	public static void start(PlayerEntity player, SoundState state, int fadeInTicks) {
		if (usable(player)) {
			SoundAuthority.start(player.name, player, state, fadeInTicks);
		}
	}

	public static boolean move(PlayerEntity player, String key, double x, double y, double z) {
		return usable(player) && SoundAuthority.update(player.name, player, key, SoundSyncCodec.MASK_POSITION, x, y, z, 0, 0, 0);
	}

	public static boolean setVolume(PlayerEntity player, String key, float volume, int fadeTicks) {
		return usable(player) && SoundAuthority.update(player.name, player, key, SoundSyncCodec.MASK_VOLUME, 0, 0, 0, volume, 0, fadeTicks);
	}

	public static boolean setPitch(PlayerEntity player, String key, float pitch, int glideTicks) {
		return usable(player) && SoundAuthority.update(player.name, player, key, SoundSyncCodec.MASK_PITCH, 0, 0, 0, 0, pitch, glideTicks);
	}

	/** Several fields at once; {@code mask} combines {@code SoundSyncCodec.MASK_*}. */
	public static boolean update(PlayerEntity player, String key, int mask, double x, double y, double z,
								 float volume, float pitch, int fadeTicks) {
		return usable(player) && SoundAuthority.update(player.name, player, key, mask, x, y, z, volume, pitch, fadeTicks);
	}

	public static void stop(PlayerEntity player, String key, int fadeTicks) {
		if (usable(player)) {
			SoundAuthority.stop(player.name, player, key, fadeTicks);
		}
	}

	public static SoundState get(PlayerEntity player, String key) {
		return player == null ? null : SoundAuthority.get(player.name, key);
	}
}
