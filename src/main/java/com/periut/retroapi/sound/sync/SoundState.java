package com.periut.retroapi.sound.sync;

import java.util.Objects;

/**
 * The desired state of one keyed sound: what plays, where, how loud. Immutable; the {@code with*}
 * methods return copies. {@code key} is chosen by the mod (prefix it with the mod id, e.g.
 * {@code "matmos:rain"}) and is how client predictions and server decisions refer to the same sound.
 */
public final class SoundState {
	public final String key;
	public final String soundId;
	public final double x, y, z;
	public final float volume;
	public final float pitch;
	public final boolean loop;

	public SoundState(String key, String soundId, double x, double y, double z, float volume, float pitch, boolean loop) {
		this.key = Objects.requireNonNull(key, "key");
		this.soundId = Objects.requireNonNull(soundId, "soundId");
		this.x = x;
		this.y = y;
		this.z = z;
		this.volume = volume;
		this.pitch = pitch;
		this.loop = loop;
	}

	public static SoundState loop(String key, String soundId, double x, double y, double z, float volume, float pitch) {
		return new SoundState(key, soundId, x, y, z, volume, pitch, true);
	}

	public static SoundState oneShot(String key, String soundId, double x, double y, double z, float volume, float pitch) {
		return new SoundState(key, soundId, x, y, z, volume, pitch, false);
	}

	public SoundState withPosition(double nx, double ny, double nz) {
		return new SoundState(key, soundId, nx, ny, nz, volume, pitch, loop);
	}

	public SoundState withVolume(float v) {
		return new SoundState(key, soundId, x, y, z, v, pitch, loop);
	}

	public SoundState withPitch(float p) {
		return new SoundState(key, soundId, x, y, z, volume, p, loop);
	}

	/** Same sound source (would not need a restart to go from one to the other). */
	public boolean sameSource(SoundState o) {
		return o != null && soundId.equals(o.soundId) && loop == o.loop;
	}

	@Override
	public boolean equals(Object o) {
		if (!(o instanceof SoundState s)) {
			return false;
		}
		return key.equals(s.key) && soundId.equals(s.soundId) && x == s.x && y == s.y && z == s.z
			&& volume == s.volume && pitch == s.pitch && loop == s.loop;
	}

	@Override
	public int hashCode() {
		return Objects.hash(key, soundId, x, y, z, volume, pitch, loop);
	}

	@Override
	public String toString() {
		return "SoundState[" + key + " " + soundId + " @" + x + "," + y + "," + z + " v" + volume + " p" + pitch
			+ (loop ? " loop" : "") + "]";
	}
}
