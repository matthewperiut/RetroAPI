package com.periut.retrotweaks.feature.threading;

/**
 * Runs light updates on a second thread, but only while the main thread is parked in a call that cannot
 * touch the world: the buffer swap on the client, the between-ticks sleep on the server.
 *
 * <p>This is a hand-off, not concurrent access. The main thread {@link #lend}s its worlds, blocks, and
 * {@link #reclaim}s them before it runs another line of game code; the light thread stops at the next
 * update boundary when asked. The two never run world code at the same moment, so nothing in the world,
 * in StationAPI's flattened chunks or in any other mod needs to be thread-safe, and every hand-off goes
 * through one monitor, which is what makes the other thread's writes visible.
 *
 * <p>Nothing here outlives a window: the lent array is dropped before the light thread waits again, so
 * a closed world is never kept alive by it.
 */
public final class LightThread {

	private LightThread() {}

	private static final Object MONITOR = new Object();
	private static LightQueue[] offer;   // guarded by MONITOR
	private static boolean busy;         // guarded by MONITOR
	private static Throwable failure;    // guarded by MONITOR
	private static Thread thread;        // guarded by MONITOR

	/** Raised by the main thread when it wants its worlds back. Read between updates by the light thread. */
	public static volatile boolean stop;

	/**
	 * Main thread only: this frame already carries part of a tick, so the main thread's own lighting
	 * budget steps aside for it. The light thread's share, during the swap, is unaffected.
	 */
	public static boolean tickFrame;

	/**
	 * Main thread: hands the worlds to the light thread if any has work. A true return MUST be paired with
	 * {@link #reclaim} in a {@code finally}, before any other world access.
	 */
	public static boolean lend(LightQueue... worlds) {
		if (worlds == null) {
			return false;
		}
		boolean work = false;
		for (LightQueue world : worlds) {
			work |= world != null && world.retrotweaks$hasLight();
		}
		if (!work) {
			return false;
		}
		synchronized (MONITOR) {
			if (thread == null) {
				thread = new Thread(LightThread::run, "RetroTweaks lighting");
				thread.setDaemon(true);
				thread.start();
			}
			stop = false;
			offer = worlds;
			MONITOR.notifyAll();
		}
		return true;
	}

	/** Main thread: takes the worlds back, waiting out the update in progress. Rethrows what the light thread threw. */
	public static void reclaim() {
		stop = true;
		Throwable thrown;
		boolean interrupted = false;
		synchronized (MONITOR) {
			offer = null;
			while (busy) {
				try {
					MONITOR.wait();
				} catch (InterruptedException e) {
					// The world is still in use over there; an interrupt cannot be allowed to release it early.
					interrupted = true;
				}
			}
			thrown = failure;
			failure = null;
		}
		if (interrupted) {
			Thread.currentThread().interrupt();
		}
		if (thrown != null) {
			// A crash in a light update is a game crash, on the thread that reports those.
			LightThread.<RuntimeException>sneak(thrown);
		}
	}

	private static void run() {
		while (true) {
			LightQueue[] worlds;
			synchronized (MONITOR) {
				while (offer == null) {
					try {
						MONITOR.wait();
					} catch (InterruptedException ignored) {
					}
				}
				worlds = offer;
				offer = null;
				busy = true;
			}
			Throwable thrown = null;
			try {
				for (LightQueue world : worlds) {
					if (world != null) {
						world.retrotweaks$drainLight(0L, true);
					}
				}
			} catch (Throwable t) {
				thrown = t;
			}
			worlds = null;
			synchronized (MONITOR) {
				busy = false;
				failure = thrown;
				MONITOR.notifyAll();
			}
		}
	}

	@SuppressWarnings("unchecked")
	private static <T extends Throwable> void sneak(Throwable t) throws T {
		throw (T) t;
	}
}
