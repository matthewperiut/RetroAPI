package com.periut.retronetwork.transport;

import com.periut.retronetwork.NetConfig;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Debug: in-process latency for the client's connection ("Simulated Ping"). Half of it holds each outgoing
 * packet before it enters the send queue, half holds each incoming packet before it enters the read
 * queue, so the round trip grows by the full value and order is kept in both directions (one thread, and
 * a scheduled executor runs equal-delay tasks in submission order). Works against any server.
 */
public final class LatencySim {

	private LatencySim() {}

	private static ScheduledExecutorService executor;

	/** Set while a held packet is being handed back to {@code sendPacket}, so it is not held twice. */
	public static final ThreadLocal<Boolean> RELEASING = ThreadLocal.withInitial(() -> false);

	/** One-way delay in ms for a connection, 0 when off or on a server-side connection. */
	public static int oneWayMs(boolean serverSide) {
		if (serverSide) return 0;
		Integer ping = NetConfig.DEBUG.simulatedPing;
		return ping == null || ping <= 0 ? 0 : ping / 2;
	}

	public static synchronized void schedule(Runnable task, int delayMs) {
		if (executor == null) {
			executor = Executors.newSingleThreadScheduledExecutor(r -> {
				Thread t = new Thread(r, "RetroNetwork latency simulator");
				t.setDaemon(true);
				return t;
			});
		}
		executor.schedule(task, delayMs, TimeUnit.MILLISECONDS);
	}
}
