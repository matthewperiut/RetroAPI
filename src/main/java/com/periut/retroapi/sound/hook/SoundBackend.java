package com.periut.retroapi.sound.hook;

/**
 * The actual playback engine behind {@link SoundHooks}. In the game it is
 * {@code com.periut.retroapi.client.sound.VanillaSoundBackend} (paulscode, through the vanilla
 * {@code SoundManager}); in tests it is a fake. Sources are identified by an opaque name chosen by the caller.
 * Volumes passed here are the caller's volume, before the player's sound setting is applied.
 */
public interface SoundBackend {
	/** Start a positional sound as source {@code name}. Returns false if nothing was started. */
	boolean start(String name, String soundId, double x, double y, double z, float volume, float pitch, boolean loop);

	/** Stop and remove the source. */
	void stop(String name);

	void setVolume(String name, float volume);

	void setPitch(String name, float pitch);

	void setPosition(String name, double x, double y, double z);

	/** Whether the engine still reports the source as playing. Engine commands are queued, so this lags a start. */
	boolean isPlaying(String name);

	/** The player's sound-volume setting (0..1). Live handles are re-applied when it changes. */
	default float masterVolume() {
		return 1.0F;
	}
}
