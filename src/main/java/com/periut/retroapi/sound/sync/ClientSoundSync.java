package com.periut.retroapi.sound.sync;

import com.periut.retroapi.sound.hook.SoundHooks;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client half of keyed sounds: local prediction reconciled against the server's decisions. Each key has
 * at most one playing handle, whoever asked for it, so a prediction and a server start of the same sound
 * never play twice.
 *
 * <h2>Rules</h2>
 * <ul>
 *   <li>{@link #predict} applies on the next sound tick (the same client tick if called from a
 *   {@link SoundHooks#addTickListener tick listener}).</li>
 *   <li>A key is <b>owned</b> by the server if the server has mentioned it, or it starts with a prefix the
 *   server declared ({@link SoundAuthority#declareOwned}; remote clients learn the list from {@code SYNC},
 *   singleplayer reads it directly). Unowned keys are pure client sounds: the prediction is final.</li>
 *   <li>Every server message about a key (start/update/stop/sync) replaces the prediction for that key:
 *   server state overrides predicted state. A later prediction may lead again.</li>
 *   <li>On an owned key, a prediction that disagrees with the server about <i>whether</i> the key plays or
 *   <i>which</i> sound it is may lead for {@link #getPredictionTimeout()} ticks; after that the client rolls
 *   back to the server's state (fading over {@link #ROLLBACK_FADE_TICKS}) and stays there until the server
 *   or the prediction changes to agree. Continuous parameters (position, volume, pitch) of a sound both
 *   sides agree on follow the most recent writer.</li>
 *   <li>One-shots are events, not state: a predicted one-shot plays at once; a server start of the same
 *   key and sound id within the timeout is treated as its confirmation and not played again.</li>
 * </ul>
 *
 * <p>Client main thread only. Lifecycle is driven by RetroAPI: world load/unload and disconnect.</p>
 */
public final class ClientSoundSync {
	public static final int DEFAULT_PREDICTION_TIMEOUT = 40;
	public static final int ROLLBACK_FADE_TICKS = 10;
	/** Loops never start at true zero (the vanilla engine refuses it); a fade-in begins here. */
	private static final float FADE_IN_FLOOR = 0.0001F;

	private static final class Entry {
		final String key;
		boolean hasPrediction;
		SoundState predicted; // null = predicted silent
		int predictedFade;
		long divergedSince = -1;
		boolean serverMentioned;
		SoundState server; // null = server says silent
		int serverFade;
		int handle = SoundHooks.NONE;
		SoundState playing;
		String predictedOneShot;
		long predictedOneShotAt;

		Entry(String key) {
			this.key = key;
		}

		void clearPrediction() {
			hasPrediction = false;
			predicted = null;
			divergedSince = -1;
		}
	}

	private static final Map<String, Entry> entries = new LinkedHashMap<>();
	private static final List<String> ownedPrefixes = new ArrayList<>();
	private static int predictionTimeout = DEFAULT_PREDICTION_TIMEOUT;
	private static long tick;

	private static final SoundSyncCodec.Handler HANDLER = new SoundSyncCodec.Handler() {
		@Override
		public void onStart(SoundState state, int fadeTicks) {
			serverStart(state, fadeTicks);
		}

		@Override
		public void onUpdate(String key, int mask, double x, double y, double z, float volume, float pitch, int fadeTicks) {
			serverUpdate(key, mask, x, y, z, volume, pitch, fadeTicks);
		}

		@Override
		public void onStop(String key, int fadeTicks) {
			serverStop(key, fadeTicks);
		}

		@Override
		public void onSync(List<String> prefixes, List<SoundState> states) {
			serverSync(prefixes, states);
		}
	};

	private ClientSoundSync() {
	}

	/** RetroAPI internal: hooks {@link #tick} into {@link SoundHooks#tick}. */
	public static void install() {
		SoundHooks.setReconciler(ClientSoundSync::tick);
	}

	private static Entry entry(String key) {
		return entries.computeIfAbsent(key, Entry::new);
	}

	// ---------------------------------------------------------------- prediction (client mod logic)

	/**
	 * Predicts that {@code state} should be heard: starts it, or updates it if the same sound already plays
	 * under that key. Call as often as you like (every tick to move a source); unchanged values cost nothing.
	 * @param fadeTicks fade-in for a start, or the fade/glide time for a volume/pitch change
	 */
	public static void predict(SoundState state, int fadeTicks) {
		Entry e = entry(state.key);
		if (!state.loop) {
			SoundHooks.play(state.soundId, state.x, state.y, state.z, state.volume, state.pitch);
			e.predictedOneShot = state.soundId;
			e.predictedOneShotAt = tick;
			return;
		}
		e.hasPrediction = true;
		e.predicted = state;
		e.predictedFade = fadeTicks;
	}

	/** Predicts that the key should be silent. */
	public static void predictStop(String key, int fadeTicks) {
		Entry e = entry(key);
		e.hasPrediction = true;
		e.predicted = null;
		e.predictedFade = fadeTicks;
	}

	/** Withdraws the prediction for a key: the server's state (or silence, for an unowned key) applies. */
	public static void clearPrediction(String key) {
		Entry e = entries.get(key);
		if (e != null) {
			e.clearPrediction();
		}
	}

	// ---------------------------------------------------------------- server input

	/** A packet from the server (or, in singleplayer, from the in-process authority). */
	public static void receive(int type, byte[] payload) {
		SoundSyncCodec.decode(type, payload, HANDLER);
	}

	static void serverStart(SoundState s, int fadeTicks) {
		Entry e = entry(s.key);
		e.serverMentioned = true;
		e.clearPrediction();
		if (!s.loop) {
			e.server = null;
			e.serverFade = 0;
			if (s.soundId.equals(e.predictedOneShot) && tick - e.predictedOneShotAt <= predictionTimeout) {
				e.predictedOneShot = null; // confirmation of what the client already played
			} else {
				SoundHooks.play(s.soundId, s.x, s.y, s.z, s.volume, s.pitch);
			}
			return;
		}
		e.server = s;
		e.serverFade = fadeTicks;
	}

	static void serverUpdate(String key, int mask, double x, double y, double z, float volume, float pitch, int fadeTicks) {
		Entry e = entries.get(key);
		if (e == null || e.server == null) {
			return;
		}
		SoundState s = e.server;
		if ((mask & SoundSyncCodec.MASK_POSITION) != 0) {
			s = s.withPosition(x, y, z);
		}
		if ((mask & SoundSyncCodec.MASK_VOLUME) != 0) {
			s = s.withVolume(volume);
		}
		if ((mask & SoundSyncCodec.MASK_PITCH) != 0) {
			s = s.withPitch(pitch);
		}
		e.server = s;
		e.serverFade = fadeTicks;
		e.clearPrediction();
	}

	static void serverStop(String key, int fadeTicks) {
		Entry e = entry(key);
		e.serverMentioned = true;
		e.server = null;
		e.serverFade = fadeTicks;
		e.clearPrediction();
	}

	static void serverSync(Collection<String> prefixes, Collection<SoundState> states) {
		ownedPrefixes.clear();
		ownedPrefixes.addAll(prefixes);
		for (Entry e : entries.values()) {
			if (e.serverMentioned || isOwned(e)) {
				e.server = null;
				e.serverFade = 0;
				e.clearPrediction();
			}
		}
		for (SoundState s : states) {
			Entry e = entry(s.key);
			e.serverMentioned = true;
			e.server = s;
			e.serverFade = 0;
			e.clearPrediction();
		}
	}

	// ---------------------------------------------------------------- lifecycle

	/** Singleplayer: the authority is in-process, so its owned prefixes apply directly. */
	public static void beginLocalSession(Collection<String> prefixes) {
		reset();
		ownedPrefixes.addAll(prefixes);
	}

	/** Multiplayer: nothing is owned until the server's {@code SYNC} says so (a server without RetroAPI never does). */
	public static void beginRemoteSession() {
		reset();
	}

	/**
	 * The client world was replaced (dimension change) while connected: every source is gone, predictions
	 * belong to the old world, but the server's state still stands and is restarted next tick.
	 */
	public static void onWorldReplaced() {
		for (Entry e : entries.values()) {
			e.handle = SoundHooks.NONE;
			e.playing = null;
			e.clearPrediction();
			e.predictedOneShot = null;
		}
	}

	/** Forget everything (disconnect / world closed). Does not touch the engine; pair with {@link SoundHooks#stopAll}. */
	public static void reset() {
		entries.clear();
		ownedPrefixes.clear();
	}

	public static void setPredictionTimeout(int ticks) {
		predictionTimeout = Math.max(0, ticks);
	}

	public static int getPredictionTimeout() {
		return predictionTimeout;
	}

	// ---------------------------------------------------------------- queries

	public static boolean isOwned(String key) {
		Entry e = entries.get(key);
		return e != null ? isOwned(e) : matchesPrefix(key);
	}

	/** The handle currently playing for the key, or {@link SoundHooks#NONE}. */
	public static int handle(String key) {
		Entry e = entries.get(key);
		return e != null && SoundHooks.isLive(e.handle) ? e.handle : SoundHooks.NONE;
	}

	/** What is playing for the key (target values, before fades finish), or null. */
	public static SoundState playing(String key) {
		Entry e = entries.get(key);
		return e != null && SoundHooks.isLive(e.handle) ? e.playing : null;
	}

	/** The server's view of the key, or null. */
	public static SoundState serverState(String key) {
		Entry e = entries.get(key);
		return e == null ? null : e.server;
	}

	public static int trackedKeys() {
		return entries.size();
	}

	private static boolean matchesPrefix(String key) {
		for (String p : ownedPrefixes) {
			if (key.startsWith(p)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isOwned(Entry e) {
		return e.serverMentioned || matchesPrefix(e.key);
	}

	// ---------------------------------------------------------------- reconcile

	/** Run once per sound tick, after the tick listeners and before fades advance. */
	public static void tick() {
		tick++;
		Iterator<Entry> it = entries.values().iterator();
		while (it.hasNext()) {
			Entry e = it.next();
			boolean owned = isOwned(e);
			SoundState desired;
			int fade;
			if (!e.hasPrediction) {
				desired = owned ? e.server : null;
				fade = e.serverFade;
			} else if (!owned) {
				desired = e.predicted;
				fade = e.predictedFade;
			} else {
				boolean agree = e.predicted == null ? e.server == null : e.predicted.sameSource(e.server);
				if (agree) {
					e.divergedSince = -1;
					desired = e.predicted;
					fade = e.predictedFade;
				} else {
					if (e.divergedSince < 0) {
						e.divergedSince = tick;
					}
					if (tick - e.divergedSince < predictionTimeout) {
						desired = e.predicted;
						fade = e.predictedFade;
					} else {
						desired = e.server;
						fade = ROLLBACK_FADE_TICKS;
					}
				}
			}
			apply(e, desired, fade);
			if (!e.hasPrediction && !e.serverMentioned && e.server == null && e.handle == SoundHooks.NONE) {
				it.remove();
			}
		}
	}

	private static void apply(Entry e, SoundState desired, int fade) {
		boolean live = SoundHooks.isLive(e.handle) && !SoundHooks.isFadingOut(e.handle);
		if (desired == null || !desired.loop) {
			if (live) {
				SoundHooks.fadeOut(e.handle, fade);
			}
			e.handle = SoundHooks.NONE;
			e.playing = null;
			return;
		}
		if (live && desired.sameSource(e.playing)) {
			SoundState was = e.playing;
			if (desired.x != was.x || desired.y != was.y || desired.z != was.z) {
				SoundHooks.setPosition(e.handle, desired.x, desired.y, desired.z);
			}
			if (desired.volume != was.volume) {
				SoundHooks.fadeTo(e.handle, desired.volume, fade);
			}
			if (desired.pitch != was.pitch) {
				SoundHooks.pitchTo(e.handle, desired.pitch, fade);
			}
			e.playing = desired;
			return;
		}
		if (live) {
			SoundHooks.fadeOut(e.handle, fade); // crossfade out the old source
		}
		float startVolume = fade > 0 ? Math.min(desired.volume, FADE_IN_FLOOR) : desired.volume;
		int h = SoundHooks.loop(desired.soundId, desired.x, desired.y, desired.z, startVolume, desired.pitch);
		if (h != SoundHooks.NONE && fade > 0) {
			SoundHooks.fadeTo(h, desired.volume, fade);
		}
		e.handle = h;
		e.playing = h == SoundHooks.NONE ? null : desired;
	}
}
