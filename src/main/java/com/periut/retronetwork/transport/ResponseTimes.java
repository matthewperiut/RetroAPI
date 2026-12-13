package com.periut.retronetwork.transport;

/**
 * Server side, per connection: how long received packets waited between the reader thread parsing them and the
 * main thread applying them ("server response time"). Written by the main thread, taken by whichever thread
 * answers the stats ping.
 */
public final class ResponseTimes {

	private long sum, max;
	private int count;

	public synchronized void record(long nanos) {
		this.sum += nanos;
		this.count++;
		if (nanos > this.max) this.max = nanos;
	}

	/** {@code {avgMs, maxMs}} since the last call (both -1 when nothing was applied), then resets. */
	public synchronized float[] take() {
		float[] r = this.count == 0 ? new float[] {-1F, -1F} : new float[] {this.sum / (float) this.count / 1.0e6F, this.max / 1.0e6F};
		this.sum = 0L;
		this.max = 0L;
		this.count = 0;
		return r;
	}
}
