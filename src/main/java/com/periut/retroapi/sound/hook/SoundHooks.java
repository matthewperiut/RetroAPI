package com.periut.retroapi.sound.hook;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.periut.retroapi.sound.api.RetroSoundCategory;

/**
 * Client sound primitives: play one-shot or looping sounds at world positions, then move, re-pitch,
 * re-volume, fade or stop them by handle. Handles are positive ints; {@link #NONE} (0) means nothing is
 * playing (unknown id, sound muted, no client). On a dedicated server there is no backend, so every call
 * is a harmless no-op.
 *
 * <p>{@link #tick()} is driven once per client tick by RetroAPI (end of {@code Minecraft.tick()}). Each tick
 * it runs the {@link #addTickListener tick listeners} (the place to put per-tick sound logic), then the
 * prediction/authority reconciler ({@code ClientSoundSync}), then advances fades, re-applies the player's
 * volume setting if it changed, forgets one-shots that finished, and restarts loops the engine dropped
 * (paulscode steals channels when they run out).</p>
 *
 * <p>All calls must be made on the client main thread. Handles are dropped on {@link #stop},
 * {@link #stopAll}, when a world is loaded/unloaded ({@code Minecraft.setWorld}) and when the sound
 * manager shuts down.</p>
 */
public final class SoundHooks {
	public static final int NONE = 0;
	/** Ticks a fresh source is trusted to be playing before the engine is asked (its commands are queued). */
	public static final int START_GRACE_TICKS = 20;
	/** How often (ticks) live sources are checked for having finished / been dropped. */
	public static final int CHECK_INTERVAL = 20;

	@FunctionalInterface
	public interface TickListener {
		void onSoundTick();
	}

	private static final class Handle {
		final String name;
		final String soundId;
		final boolean loop;
		double x, y, z;
		float volume, pitch;
		/** {@link RetroSoundCategory#volumeFor} of the sound id, applied on top of {@link #volume}. */
		float category = 1.0F;
		int age;
		// volume fade
		float volFrom, volTo;
		int volTicks, volAge;
		boolean stopAfterFade;
		// pitch glide
		float pitchFrom, pitchTo;
		int pitchTicks, pitchAge;

		Handle(String name, String soundId, boolean loop, double x, double y, double z, float volume, float pitch) {
			this.name = name;
			this.soundId = soundId;
			this.loop = loop;
			this.x = x;
			this.y = y;
			this.z = z;
			this.volume = volume;
			this.pitch = pitch;
		}
	}

	private static final Map<Integer, Handle> live = new LinkedHashMap<>();
	private static final List<TickListener> listeners = new ArrayList<>();
	private static SoundBackend backend;
	private static Runnable reconciler;
	private static int nextHandle = 1;
	private static float lastMaster = -1.0F;

	private SoundHooks() {
	}

	/**
	 * Called by the sound manager mixin once the engine exists, and again when {@code forceResourceReload}
	 * builds a new manager. The paulscode system is static and outlives the manager, so the old backend
	 * stops our sources first (otherwise a forgotten loop would play forever).
	 */
	public static void setBackend(SoundBackend b) {
		if (backend != b) {
			stopAll();
		}
		backend = b;
		lastMaster = b == null ? -1.0F : b.masterVolume();
	}

	public static boolean hasBackend() {
		return backend != null;
	}

	// ---------------------------------------------------------------- start

	/**
	 * One-shot sound.
	 * @param soundId the same "modid:path" (or vanilla "step.stone") string used by RetroSounds
	 * @return a handle, or {@link #NONE} if no sound was started
	 */
	public static int play(String soundId, double x, double y, double z, float volume, float pitch) {
		return start(soundId, x, y, z, volume, pitch, false);
	}

	/** Looping sound: plays until {@link #stop}/{@link #fadeOut}, world change or shutdown. */
	public static int loop(String soundId, double x, double y, double z, float volume, float pitch) {
		return start(soundId, x, y, z, volume, pitch, true);
	}

	public static int start(String soundId, double x, double y, double z, float volume, float pitch, boolean loop) {
		if (backend == null || soundId == null) {
			return NONE;
		}
		int handle = nextHandle++;
		if (nextHandle < 1) {
			nextHandle = 1;
		}
		String name = "retroapi_hook_" + handle;
		// A muted category skips one-shots; a loop is tracked without a source and started by advance()
		// once the category is audible again, so its owner's handle stays valid.
		float category = RetroSoundCategory.volumeFor(soundId);
		if (category <= 0.0F && !loop) {
			return NONE;
		}
		if (category > 0.0F && !backend.start(name, soundId, x, y, z, volume * category, pitch, loop)) {
			return NONE;
		}
		Handle h = new Handle(name, soundId, loop, x, y, z, volume, pitch);
		h.category = category;
		live.put(handle, h);
		return handle;
	}

	// ---------------------------------------------------------------- stop

	/** Stops and forgets the sound. Unknown, {@link #NONE} or already-stopped handles are ignored. */
	public static void stop(int handle) {
		Handle h = live.remove(handle);
		if (h != null && backend != null) {
			backend.stop(h.name);
		}
	}

	/** Fades to silence over {@code ticks}, then stops. {@code ticks <= 0} stops now. */
	public static void fadeOut(int handle, int ticks) {
		Handle h = live.get(handle);
		if (h == null) {
			return;
		}
		if (ticks <= 0) {
			stop(handle);
			return;
		}
		beginFade(h, 0.0F, ticks);
		h.stopAfterFade = true;
	}

	public static void stopAll() {
		if (backend != null) {
			for (Handle h : live.values()) {
				backend.stop(h.name);
			}
		}
		live.clear();
	}

	/** Forget everything without touching the engine (the engine is already gone). */
	public static void dropAll() {
		live.clear();
	}

	// ---------------------------------------------------------------- change

	/** Volume is multiplied by the player's sound-volume setting, as vanilla does. Cancels a running fade. */
	public static void setVolume(int handle, float volume) {
		Handle h = live.get(handle);
		if (h != null) {
			h.volTicks = 0;
			h.stopAfterFade = false;
			applyVolume(h, volume);
		}
	}

	/** Linear volume fade from the current volume to {@code target} over {@code ticks} (20 per second). */
	public static void fadeTo(int handle, float target, int ticks) {
		Handle h = live.get(handle);
		if (h == null) {
			return;
		}
		h.stopAfterFade = false;
		if (ticks <= 0) {
			h.volTicks = 0;
			applyVolume(h, target);
		} else {
			beginFade(h, target, ticks);
		}
	}

	/** Cancels a running pitch glide. */
	public static void setPitch(int handle, float pitch) {
		Handle h = live.get(handle);
		if (h != null) {
			h.pitchTicks = 0;
			applyPitch(h, pitch);
		}
	}

	/** Linear pitch glide to {@code target} over {@code ticks}. */
	public static void pitchTo(int handle, float target, int ticks) {
		Handle h = live.get(handle);
		if (h == null) {
			return;
		}
		if (ticks <= 0) {
			h.pitchTicks = 0;
			applyPitch(h, target);
		} else {
			h.pitchFrom = h.pitch;
			h.pitchTo = target;
			h.pitchTicks = ticks;
			h.pitchAge = 0;
		}
	}

	/** Moves the source. Call it every tick to follow an entity. */
	public static void setPosition(int handle, double x, double y, double z) {
		Handle h = live.get(handle);
		if (h != null && (h.x != x || h.y != y || h.z != z)) {
			h.x = x;
			h.y = y;
			h.z = z;
			if (backend != null) {
				backend.setPosition(h.name, x, y, z);
			}
		}
	}

	// ---------------------------------------------------------------- query

	/** True while the handle is tracked: not stopped, and (one-shots) not yet seen to have finished. */
	public static boolean isLive(int handle) {
		return live.containsKey(handle);
	}

	public static boolean isLooping(int handle) {
		Handle h = live.get(handle);
		return h != null && h.loop;
	}

	public static boolean isFadingOut(int handle) {
		Handle h = live.get(handle);
		return h != null && h.stopAfterFade;
	}

	/** Current (possibly mid-fade) volume, or 0 for a dead handle. */
	public static float getVolume(int handle) {
		Handle h = live.get(handle);
		return h == null ? 0.0F : h.volume;
	}

	public static float getPitch(int handle) {
		Handle h = live.get(handle);
		return h == null ? 0.0F : h.pitch;
	}

	/** {x, y, z} or null for a dead handle. */
	public static double[] getPosition(int handle) {
		Handle h = live.get(handle);
		return h == null ? null : new double[]{h.x, h.y, h.z};
	}

	public static String getSoundId(int handle) {
		Handle h = live.get(handle);
		return h == null ? null : h.soundId;
	}

	public static int liveCount() {
		return live.size();
	}

	// ---------------------------------------------------------------- tick

	/** Per-tick hook for sound logic, run on the client main thread before reconciliation and fades. */
	public static void addTickListener(TickListener listener) {
		listeners.add(listener);
	}

	public static void removeTickListener(TickListener listener) {
		listeners.remove(listener);
	}

	/** RetroAPI internal: the prediction/authority reconciler, run between the listeners and the fades. */
	public static void setReconciler(Runnable r) {
		reconciler = r;
	}

	private static final java.util.Set<Class<?>> FAILED_LISTENERS = java.util.concurrent.ConcurrentHashMap.newKeySet();

	/** Driven once per client tick by RetroAPI. Tests call it directly. */
	public static void tick() {
		for (TickListener l : listeners.toArray(new TickListener[0])) {
			try {
				l.onSoundTick();
			} catch (RuntimeException e) {
				if (FAILED_LISTENERS.add(l.getClass())) {
					com.periut.retroapi.RetroAPI.LOGGER.warn("Sound tick listener {} failed (further failures not logged)", l.getClass().getName(), e);
				}
			}
		}
		if (reconciler != null) {
			reconciler.run();
		}
		advance();
	}

	private static void advance() {
		if (backend == null) {
			return;
		}
		float master = backend.masterVolume();
		boolean masterChanged = master != lastMaster;
		lastMaster = master;

		Iterator<Map.Entry<Integer, Handle>> it = live.entrySet().iterator();
		while (it.hasNext()) {
			Handle h = it.next().getValue();
			h.age++;
			float category = RetroSoundCategory.volumeFor(h.soundId);
			boolean categoryChanged = category != h.category;
			h.category = category;
			if (h.volTicks > 0) {
				h.volAge++;
				float t = Math.min(1.0F, h.volAge / (float) h.volTicks);
				applyVolume(h, h.volFrom + (h.volTo - h.volFrom) * t);
				if (t >= 1.0F) {
					h.volTicks = 0;
					if (h.stopAfterFade) {
						backend.stop(h.name);
						it.remove();
						continue;
					}
				}
			} else if (masterChanged || categoryChanged) {
				applyVolume(h, h.volume);
			}
			if (h.pitchTicks > 0) {
				h.pitchAge++;
				float t = Math.min(1.0F, h.pitchAge / (float) h.pitchTicks);
				applyPitch(h, h.pitchFrom + (h.pitchTo - h.pitchFrom) * t);
				if (t >= 1.0F) {
					h.pitchTicks = 0;
				}
			}
			if (h.age >= START_GRACE_TICKS && h.age % CHECK_INTERVAL == 0 && !backend.isPlaying(h.name)) {
				if (!h.loop) {
					backend.stop(h.name); // frees the source
					it.remove();
				} else if (h.volume > 0.0F && h.category > 0.0F && master > 0.0F) {
					// The engine dropped a loop (channel stolen), or its category was muted when it began.
					if (!backend.start(h.name, h.soundId, h.x, h.y, h.z, h.volume * h.category, h.pitch, true)) {
						it.remove();
					} else {
						h.age = 0;
					}
				}
			}
		}
	}

	private static void beginFade(Handle h, float target, int ticks) {
		h.volFrom = h.volume;
		h.volTo = target;
		h.volTicks = ticks;
		h.volAge = 0;
	}

	private static void applyVolume(Handle h, float volume) {
		h.volume = Math.max(0.0F, volume);
		if (backend != null) {
			backend.setVolume(h.name, h.volume * h.category);
		}
	}

	private static void applyPitch(Handle h, float pitch) {
		h.pitch = pitch;
		if (backend != null) {
			backend.setPitch(h.name, pitch);
		}
	}
}
