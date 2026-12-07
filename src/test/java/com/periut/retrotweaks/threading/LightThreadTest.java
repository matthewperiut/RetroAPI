package com.periut.retrotweaks.threading;

import com.periut.retrotweaks.feature.threading.LightQueue;
import com.periut.retrotweaks.feature.threading.LightThread;

/**
 * Offline check of the {@link LightThread} hand-off: the two threads must never be inside the world at
 * once, reclaim must wait out the update in progress, and a crash over there must surface here.
 */
public final class LightThreadTest {

	/** Stands in for a world. Deliberately unsynchronized: only the hand-off protects it. */
	private static final class FakeWorld implements LightQueue {
		int pending;
		int done;
		Thread inside;
		boolean overlap;
		boolean explode;

		void enter() {
			if (this.inside != null) {
				this.overlap = true;
			}
			this.inside = Thread.currentThread();
		}

		@Override
		public boolean retrotweaks$hasLight() {
			return this.pending > 0;
		}

		@Override
		public boolean retrotweaks$drainLight(long deadlineNanos, boolean lent) {
			while (this.pending > 0) {
				this.enter();
				if (this.explode) {
					this.inside = null;
					throw new IllegalStateException("boom");
				}
				this.pending--;
				this.done++;
				Thread.onSpinWait();
				this.inside = null;
				if (LightThread.stop) {
					break;
				}
			}
			return this.pending > 0;
		}
	}

	public static void main(String[] args) {
		FakeWorld world = new FakeWorld();
		if (LightThread.lend(world)) {
			throw new AssertionError("lent a world with nothing queued");
		}

		int queued = 0;
		for (int frame = 0; frame < 20_000; frame++) {
			// "Game code": only legal while the world is not lent.
			world.enter();
			world.pending += 3;
			queued += 3;
			world.inside = null;

			if (LightThread.lend(world)) {
				LightThread.reclaim();
			}
		}
		while (LightThread.lend(world)) {
			Thread.yield();
			LightThread.reclaim();
		}
		if (world.overlap) {
			throw new AssertionError("both threads were inside the world at once");
		}
		if (world.done != queued || world.pending != 0) {
			throw new AssertionError("lost updates: " + world.done + " of " + queued);
		}

		world.pending = 1;
		world.explode = true;
		try {
			if (LightThread.lend(world)) {
				Thread.sleep(50);
				LightThread.reclaim();
			}
			throw new AssertionError("light thread crash was swallowed");
		} catch (IllegalStateException expected) {
		} catch (InterruptedException e) {
			throw new AssertionError(e);
		}
		System.out.println("LightThreadTest: ok, " + queued + " updates handed off");
	}
}
