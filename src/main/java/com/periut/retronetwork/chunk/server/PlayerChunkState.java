package com.periut.retronetwork.chunk.server;

import net.minecraft.util.math.ChunkPos;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/** Per-player chunk streaming state. Main thread, except {@link #ackedPending}. */
public final class PlayerChunkState {

	/** Jobs compressing for this player. */
	int inFlight;
	/** Full chunks sent by {@link ChunkSender} since this player object exists. */
	int sent;
	/** Chunks the client said it applied (clamped to {@link #sent}). */
	int acked;
	boolean ackSeen;
	/** Last tick: the client announced the ack channel and has acked at least once. */
	boolean ackActive;
	int lastAckTick;
	int windowStalls;
	/** Acks from the network thread, folded in by {@link #absorbAcks}. */
	final AtomicInteger ackedPending = new AtomicInteger();
	/** Chunks whose off-thread snapshot went stale once; the next one is built in a single tick. */
	final Set<ChunkPos> syncNext = new HashSet<>();
	/** Chunks this player is in a {@code TrackedChunk} of (told to load), keyed by {@link ChunkSender#key} with dimension 0. */
	final Set<Long> tracked = new HashSet<>();
	/** Pending chunks passed over because their decoration was not complete yet: when first passed over (tick). */
	final java.util.Map<ChunkPos, Integer> undecoratedSince = new java.util.HashMap<>();

	// Fill tracking for the [RCHUNK] log (also used with the vanilla sender).
	boolean filling;
	long fillStartNanos;
	int fillChunks;
	long fillBytes;
	int fillStartPending;
	public int vanillaSent;
	public long vanillaBytes;

	void absorbAcks() {
		int n = this.ackedPending.getAndSet(0);
		if (n > 0) {
			this.ackSeen = true;
			this.lastAckTick = ChunkSender.currentTick();
			this.acked = Math.min(this.sent, this.acked + n);
		}
	}
}
