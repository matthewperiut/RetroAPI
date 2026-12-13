package com.periut.retronetwork.transport;

/** Duck interface {@code ConnectionMixin} adds to {@link net.minecraft.network.Connection}. */
public interface NetConnection {

	/**
	 * Applies up to {@code max} received packets now, on the calling (main) thread, exactly as
	 * {@code Connection.tick()} would. Returns how many were applied. Leaves timeouts, disconnect
	 * handling and the writer interrupt to the vanilla tick.
	 */
	int retronetwork$drain(int max);

	/**
	 * Applies at least {@code min} queued packets, then keeps going while the queue is not empty and less than
	 * {@code budgetNanos} has passed since the call began ({@code budgetNanos <= 0}: exactly {@code min}).
	 */
	int retronetwork$drainFor(int min, long budgetNanos);

	/** Server side: how long packets applied on this connection waited for the main thread. */
	ResponseTimes retronetwork$responseTimes();

	/** Packets received and not yet applied. */
	int retronetwork$queued();
}
