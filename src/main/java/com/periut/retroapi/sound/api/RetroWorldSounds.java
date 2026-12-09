package com.periut.retroapi.sound.api;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import java.util.function.Predicate;

/**
 * Who hears a one-shot world sound. Common code; safe on both sides.
 *
 * <p>Beta 1.7.3 has no sound packet. {@code world.playSound(...)} only reaches the listeners of the
 * world it is called on: in singleplayer that is the game's renderer (you hear it), on a dedicated
 * server it is nobody, and on a multiplayer client it is that client alone. Vanilla relies on every
 * client simulating the same thing itself (block place/break prediction, mob sounds from the client's
 * copy of the mob, note blocks and explosions from their own packets). RetroAPI keeps that: a plain
 * {@code world.playSound} is <b>never</b> sent anywhere. Sending a sound to clients is explicit:
 *
 * <ul>
 * <li>{@link #playFromServer} works like modern Minecraft's {@code level.playSound(player, ...)}.
 * On the server (and in singleplayer) it plays the sound and sends it to every player in hearing
 * range of this world <b>except</b> {@code excluded}, who is expected to have played it already
 * (client prediction). On a multiplayer client it plays only when {@code excluded} is the local
 * player (that is the prediction) and otherwise does nothing, because the server sends it. So code
 * that runs on both sides plays exactly once for everyone, and code that runs on the server only
 * also plays exactly once for everyone when {@code excluded} is {@code null}.</li>
 * <li>{@link #playToAll} is {@code playFromServer(world, null, ...)}: machines, explosions, mod events.
 * Use it for any server-side sound nobody's client predicts.</li>
 * <li>{@link #playLocal} plays on this side only and is never sent (client effects, GUI clicks, or
 * code that the client simulates itself, the way vanilla mobs and projectiles do).</li>
 * </ul>
 *
 * <p>Two vanilla paths are relayed for you, both excluding the acting player because their own client
 * predicts them: sounds played while the server handles a player's right click (placing a block, using
 * an item or a block), and a player's footsteps. Note blocks, pistons and explosions are never relayed:
 * vanilla's own packets already make each client play them.
 *
 * <p>Range is vanilla's: 16 blocks, or {@code 16 * volume} above volume 1.
 */
public final class RetroWorldSounds {
	private RetroWorldSounds() {
	}

	/** Marker for "not relaying". A {@code null} relay target means "everyone". */
	private static final Object NOT_RELAYING = new Object();

	private static Object relay = NOT_RELAYING;
	private static Thread relayThread;

	/** Set by RetroAPI's client: is this player the one this client controls? Always false elsewhere. */
	private static Predicate<PlayerEntity> localPlayer = p -> false;

	/**
	 * Play at a position. Server/singleplayer: play and send to every player in range except
	 * {@code excluded}. Multiplayer client: play only if {@code excluded} is the local player.
	 *
	 * @param excluded the player whose client already played it (prediction), or {@code null} for everyone
	 */
	public static void playFromServer(World world, PlayerEntity excluded, double x, double y, double z, String sound, float volume, float pitch) {
		if (world == null || sound == null || sound.isEmpty()) return;
		if (world.isRemote) {
			if (excluded != null && localPlayer.test(excluded)) {
				world.playSound(x, y, z, sound, volume, pitch);
			}
			return;
		}
		Object prev = beginRelay(excluded);
		try {
			world.playSound(x, y, z, sound, volume, pitch);
		} finally {
			endRelay(prev);
		}
	}

	/** {@link #playFromServer} at an entity, positioned as vanilla's {@code world.playSound(entity, ...)}. */
	public static void playFromServer(World world, PlayerEntity excluded, Entity at, String sound, float volume, float pitch) {
		if (at == null) return;
		playFromServer(world, excluded, at.x, at.y - at.standingEyeHeight, at.z, sound, volume, pitch);
	}

	/** Server-originated sound everyone in range hears once. No-op on a multiplayer client. */
	public static void playToAll(World world, double x, double y, double z, String sound, float volume, float pitch) {
		playFromServer(world, null, x, y, z, sound, volume, pitch);
	}

	/** {@link #playToAll} at an entity. */
	public static void playToAll(World world, Entity at, String sound, float volume, float pitch) {
		playFromServer(world, null, at, sound, volume, pitch);
	}

	/** This side only, never sent. Same as vanilla's {@code world.playSound}. */
	public static void playLocal(World world, double x, double y, double z, String sound, float volume, float pitch) {
		if (world != null && sound != null && !sound.isEmpty()) {
			world.playSound(x, y, z, sound, volume, pitch);
		}
	}

	// ---- relay scope: for mixins that wrap vanilla code whose sounds should be sent ----

	/**
	 * Every {@code world.playSound} on this thread until {@link #endRelay} is sent to the players in
	 * range except {@code excluded} ({@code null} = all). Pair with {@code endRelay(returnedValue)} in a
	 * {@code finally}. Scopes nest.
	 */
	public static Object beginRelay(PlayerEntity excluded) {
		Object prev = relay;
		relay = excluded;
		relayThread = Thread.currentThread();
		return prev;
	}

	/** Stop relaying until {@link #endRelay}: for code whose sound vanilla already sends by packet. */
	public static Object suspendRelay() {
		Object prev = relay;
		relay = NOT_RELAYING;
		return prev;
	}

	public static void endRelay(Object previous) {
		relay = previous;
	}

	/** Server side: is the sound being played right now to be sent? */
	public static boolean isRelaying() {
		return relay != NOT_RELAYING && Thread.currentThread() == relayThread;
	}

	/** Server side: who must not be sent the current relayed sound ({@code null} = nobody). */
	public static PlayerEntity relayExcluded() {
		return relay instanceof PlayerEntity p ? p : null;
	}

	/** RetroAPI's client entrypoint. */
	public static void setLocalPlayerTest(Predicate<PlayerEntity> test) {
		localPlayer = test;
	}
}
