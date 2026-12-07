package com.periut.retroapi.sound.sync;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Server half of keyed sounds: the authoritative table of which keyed sounds each player should hear.
 * Mods normally call {@link RetroSoundAuthority} (takes a {@code PlayerEntity}); this core is keyed by
 * player name and has no game classes, so it can be tested offline.
 *
 * <p>Every change is recorded in the table and handed to the {@link Transport}: on a dedicated server
 * that is an OSL packet (dropped if the player is not play-ready yet; the full {@code SYNC} sent at
 * {@code PLAY_READY} catches up), in singleplayer it is a direct in-process call into
 * {@link ClientSoundSync} carrying the same bytes. With no transport (a client in multiplayer) nothing is
 * recorded or sent.</p>
 *
 * <p>Server thread only.</p>
 */
public final class SoundAuthority {
	/** Where encoded packets go. {@code player} is the PlayerEntity if the caller had one, else null. */
	public interface Transport {
		void send(String playerName, Object player, int type, byte[] payload);
	}

	private static final Map<String, Map<String, SoundState>> tables = new HashMap<>();
	private static final Set<String> ownedPrefixes = new LinkedHashSet<>();
	private static Transport transport;

	private SoundAuthority() {
	}

	/** RetroAPI internal: the dedicated-server network transport, or the singleplayer local one. */
	public static void setTransport(Transport t) {
		transport = t;
	}

	public static boolean isActive() {
		return transport != null;
	}

	/**
	 * Declares that keys starting with {@code prefix} are decided by the server. Call it from
	 * {@code initRetro} (both sides). A client prediction on such a key that the server does not confirm
	 * within {@link ClientSoundSync#getPredictionTimeout()} ticks is rolled back. Keys outside every owned
	 * prefix are client-only until the server mentions them. The list reaches remote clients in {@code SYNC}.
	 */
	public static void declareOwned(String prefix) {
		ownedPrefixes.add(prefix);
	}

	public static List<String> ownedPrefixes() {
		return new ArrayList<>(ownedPrefixes);
	}

	// ---------------------------------------------------------------- changes

	public static void start(String playerName, Object player, SoundState state, int fadeInTicks) {
		if (transport == null) {
			return;
		}
		Map<String, SoundState> table = tables.computeIfAbsent(playerName, k -> new LinkedHashMap<>());
		if (state.loop) {
			table.put(state.key, state);
		} else {
			table.remove(state.key); // a one-shot is an event, not state: never replayed by SYNC
		}
		transport.send(playerName, player, SoundSyncCodec.START, SoundSyncCodec.start(state, fadeInTicks));
	}

	/**
	 * Changes fields of a sound the server started; {@code mask} is a combination of
	 * {@code SoundSyncCodec.MASK_*}. Returns false (and sends nothing) if the key is not playing for that
	 * player.
	 */
	public static boolean update(String playerName, Object player, String key, int mask, double x, double y, double z,
								 float volume, float pitch, int fadeTicks) {
		if (transport == null) {
			return false;
		}
		Map<String, SoundState> table = tables.get(playerName);
		SoundState s = table == null ? null : table.get(key);
		if (s == null) {
			return false;
		}
		if ((mask & SoundSyncCodec.MASK_POSITION) != 0) {
			s = s.withPosition(x, y, z);
		}
		if ((mask & SoundSyncCodec.MASK_VOLUME) != 0) {
			s = s.withVolume(volume);
		}
		if ((mask & SoundSyncCodec.MASK_PITCH) != 0) {
			s = s.withPitch(pitch);
		}
		table.put(key, s);
		transport.send(playerName, player, SoundSyncCodec.UPDATE,
			SoundSyncCodec.update(key, mask, x, y, z, volume, pitch, fadeTicks));
		return true;
	}

	/** Stops the key for that player (even one the server never started: it overrides a prediction). */
	public static void stop(String playerName, Object player, String key, int fadeTicks) {
		if (transport == null) {
			return;
		}
		Map<String, SoundState> table = tables.get(playerName);
		if (table != null) {
			table.remove(key);
		}
		transport.send(playerName, player, SoundSyncCodec.STOP, SoundSyncCodec.stop(key, fadeTicks));
	}

	/** Sends the player's full table (and the owned prefixes). RetroAPI calls it at {@code PLAY_READY}. */
	public static void sendSync(String playerName, Object player) {
		if (transport == null) {
			return;
		}
		transport.send(playerName, player, SoundSyncCodec.SYNC, SoundSyncCodec.sync(ownedPrefixes, snapshot(playerName)));
	}

	// ---------------------------------------------------------------- queries / lifecycle

	public static Collection<SoundState> snapshot(String playerName) {
		Map<String, SoundState> table = tables.get(playerName);
		return table == null ? Collections.emptyList() : new ArrayList<>(table.values());
	}

	public static SoundState get(String playerName, String key) {
		Map<String, SoundState> table = tables.get(playerName);
		return table == null ? null : table.get(key);
	}

	/** Player left: forget their table. A mod re-asserts its sounds when they come back. */
	public static void forget(String playerName) {
		tables.remove(playerName);
	}

	/** Forget every table (singleplayer world closed, server stopping). */
	public static void forgetAll() {
		tables.clear();
	}
}
