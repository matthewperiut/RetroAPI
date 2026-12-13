package com.periut.retronetwork.transport;

import java.util.concurrent.locks.LockSupport;

/**
 * "Wake On Packet": the dedicated server's run loop waits between its tick checks in a park instead of
 * {@code Thread.sleep(1)}, and a reader thread that queues a player packet unparks it, so the packet is
 * applied (by {@code ServerPacketDrainMixin}, at the top of the loop) at once rather than at the next 1 ms poll.
 *
 * <p>The two volatiles make a missed wake impossible: the reader sets {@code pending} then reads
 * {@code parked}; the main thread sets {@code parked} then reads {@code pending}, so at least one of them sees
 * the other's write. A stray unpark only shortens a later park, which every park caller tolerates.
 */
public final class ServerWake {
	private ServerWake() {}

	private static volatile Thread main;
	private static volatile boolean parked, pending;

	/** Reader threads, after queueing a packet for the main thread. */
	public static void packetQueued() {
		pending = true;
		if (parked) {
			Thread t = main;
			if (t != null) LockSupport.unpark(t);
		}
	}

	/** Main thread, in place of the run loop's {@code sleep(millis)}. */
	public static void await(long millis) {
		main = Thread.currentThread();
		parked = true;
		try {
			if (!pending) LockSupport.parkNanos(millis * 1_000_000L);
		} finally {
			parked = false;
			pending = false;
		}
	}
}
