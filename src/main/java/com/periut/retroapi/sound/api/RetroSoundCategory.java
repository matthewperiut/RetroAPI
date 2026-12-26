package com.periut.retroapi.sound.api;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.DoubleSupplier;

/**
 * Sound volume categories on top of Beta's single "Sound" volume. A category is a set of sound ids
 * (exact ids, or prefixes such as {@code "mymod:"} or {@code "ambient.cave."}) plus a volume source
 * (0..1) that a settings screen supplies. On the client every sound played through
 * {@link com.periut.retroapi.sound.hook.SoundHooks} or vanilla's positional
 * {@code SoundManager.playSound} is scaled by the categories it belongs to; at 0 new one-shots are
 * skipped, and running sounds are muted until the volume comes back.
 *
 * <p>Safe in common code (no client classes). Tag a mod's ambience with
 * {@code RetroSoundCategory.AMBIENT.include("mymod:")}. Vanilla cave ambience is in {@link #AMBIENT} by
 * default; rain and thunder are not (they stay under the normal sound volume).</p>
 */
public final class RetroSoundCategory {
	private static final List<RetroSoundCategory> ALL = new CopyOnWriteArrayList<>();

	/** Environmental ambience: birds, wind, caves, insects and the like. */
	public static final RetroSoundCategory AMBIENT = new RetroSoundCategory("ambient").include("ambient.cave.");

	/** Sounds that do not get quieter with distance, only panned: ambience played around the player, who then walks on. */
	public static final RetroSoundCategory NO_FALLOFF = new RetroSoundCategory("no_falloff");

	private final String name;
	private final List<String> ids = new CopyOnWriteArrayList<>();
	private volatile DoubleSupplier volume = () -> 1.0;

	private RetroSoundCategory(String name) {
		this.name = name;
		ALL.add(this);
	}

	public String name() {
		return name;
	}

	/** Adds a sound id; an entry ending in {@code ':'} or {@code '.'} is a prefix. */
	public RetroSoundCategory include(String idOrPrefix) {
		if (idOrPrefix != null && !idOrPrefix.isEmpty() && !ids.contains(idOrPrefix)) {
			ids.add(idOrPrefix);
		}
		return this;
	}

	public boolean contains(String soundId) {
		if (soundId == null) {
			return false;
		}
		for (String id : ids) {
			char last = id.charAt(id.length() - 1);
			if ((last == ':' || last == '.') ? soundId.startsWith(id) : soundId.equals(id)) {
				return true;
			}
		}
		return false;
	}

	/** Where the volume (0..1, 0 = off) comes from; read on every play and once per client tick. */
	public void setVolumeSource(DoubleSupplier source) {
		this.volume = source == null ? () -> 1.0 : source;
	}

	public float volume() {
		double v = volume.getAsDouble();
		return v != v ? 1.0F : (float) Math.max(0.0, Math.min(1.0, v));
	}

	/** Product of the volumes of every category containing {@code soundId}; 1 if none does. */
	public static float volumeFor(String soundId) {
		float f = 1.0F;
		for (RetroSoundCategory c : ALL) {
			if (c.contains(soundId)) {
				f *= c.volume();
			}
		}
		return f;
	}
}
