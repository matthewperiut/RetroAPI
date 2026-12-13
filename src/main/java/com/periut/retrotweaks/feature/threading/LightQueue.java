package com.periut.retrotweaks.feature.threading;

/** A world's pending light updates, as {@link LightThread} sees them. Implemented on {@code World} by mixin. */
public interface LightQueue {

	boolean retrotweaks$hasLight();

	/** Light updates waiting. */
	default int retrotweaks$lightBacklog() {
		return this.retrotweaks$hasLight() ? 1 : 0;
	}

	/**
	 * Runs queued light updates, newest first like vanilla, and returns whether any are left.
	 *
	 * @param deadlineNanos {@code System.nanoTime()} to stop at; ignored when {@code lent}
	 * @param lent          true on the light thread, which stops when {@link LightThread#stop} is raised instead
	 */
	boolean retrotweaks$drainLight(long deadlineNanos, boolean lent);
}
