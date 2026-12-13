package com.periut.retronetwork.chunk.server;

import com.periut.retronetwork.chunk.ChunkConfig;
import com.periut.retronetwork.chunk.RetroChunks;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;

import java.util.zip.Deflater;

/**
 * The {@code [RCHUNK]} measurements (Chunk Log option or {@code -Dretronetwork.chunk.log=true}): how long a
 * player's view takes to fill, chunk bytes, main-thread time spent building chunk packets (vanilla's sender
 * and this one), worker time, time spent in ChunkMap tracking (that is where chunks are loaded and generated),
 * and server tick times. {@code -Dretronetwork.chunk.formatstats=true} also compresses every sent chunk a few
 * other ways, to size the wire format alternatives discussed in the design doc.
 */
public final class ChunkStats {

	private ChunkStats() {}

	public static final boolean FORMAT_STATS = Boolean.getBoolean("retronetwork.chunk.formatstats");

	static long mainNanos, workerNanos;
	static int dropped, restarted, redecorated, resent;
	private static long vanillaNanos;
	private static int chunks;
	private static long bytes;
	private static long trackNanos;
	private static long tickStart, tickSum, tickMax;
	private static int ticks, slowTicks, reportTick;

	// ------------------------------------------------------------------ hooks

	static void chunkSent(PlayerChunkState state, int size) {
		chunks++;
		bytes += size;
		state.fillChunks++;
		state.fillBytes += size;
	}

	/** Vanilla's own sender (Paced Chunk Sender off): one packet built in {@code playerTick}. */
	public static void vanillaChunk(ServerPlayerEntity player, long nanos, int size) {
		vanillaNanos += nanos;
		chunks++;
		bytes += size;
		PlayerChunkState state = ((ChunkPlayer) player).retronetwork$chunkState();
		state.fillChunks++;
		state.fillBytes += size;
	}

	public static void tracking(long nanos) {
		trackNanos += nanos;
	}

	public static void tickStart() {
		tickStart = System.nanoTime();
	}

	public static void tickEnd() {
		long t = System.nanoTime() - tickStart;
		ticks++;
		tickSum += t;
		tickMax = Math.max(tickMax, t);
		if (t > 50_000_000L) slowTicks++;
	}

	static void trackFill(ServerPlayerEntity player, PlayerChunkState state) {
		boolean busy = !player.pendingChunkUpdates.isEmpty() || state.inFlight > 0;
		if (busy && !state.filling) {
			state.filling = true;
			state.fillStartNanos = System.nanoTime();
			state.fillChunks = 0;
			state.fillBytes = 0;
			state.fillStartPending = player.pendingChunkUpdates.size();
		} else if (!busy && state.filling) {
			state.filling = false;
			if (ChunkConfig.log() && state.fillChunks > 0) {
				RetroChunks.LOGGER.info("[RCHUNK] fill {}: {} chunks ({} queued at start) in {} ms, {} KB, sender={}, acks={}, window stalls={}",
					player.name, state.fillChunks, state.fillStartPending, (System.nanoTime() - state.fillStartNanos) / 1_000_000,
					state.fillBytes / 1024, ChunkSender.active() ? "paced" : "vanilla", state.ackActive, state.windowStalls);
				state.windowStalls = 0;
			}
		}
	}

	static void maybeReport(MinecraftServer server) {
		int now = ChunkSender.currentTick();
		if (now - reportTick < 100) return;
		reportTick = now;
		if (ChunkConfig.log() && (chunks > 0 || slowTicks > 0)) {
			RetroChunks.LOGGER.info(String.format("[RCHUNK] 5s: tick avg %.1f max %.1f ms (%d over 50) | chunks %d, %d KB (%.1f KB/chunk)"
					+ " | main-thread build %.1f ms (vanilla %.1f) | worker deflate %.1f ms | tracking/load %.1f ms | dropped %d restarted %d resent-decorated %d%s",
				ticks == 0 ? 0 : tickSum / 1e6 / ticks, tickMax / 1e6, slowTicks, chunks, bytes / 1024,
				chunks == 0 ? 0 : bytes / 1024.0 / chunks, mainNanos / 1e6, vanillaNanos / 1e6, workerNanos / 1e6,
				trackNanos / 1e6, dropped, restarted, redecorated, formatReport()));
		}
		if (ChunkConfig.log()) {
			for (ServerPlayerEntity player : server.playerManager.players) {
				PlayerChunkState state = ((ChunkPlayer) player).retronetwork$chunkState();
				if (player.pendingChunkUpdates.isEmpty() && state.inFlight == 0) continue;
				RetroChunks.LOGGER.info("[RCHUNK] waiting {}: pending {}, compressing {}, world packets queued {}, bytes queued {}, acks {} (sent {} acked {})",
					player.name, player.pendingChunkUpdates.size(), state.inFlight, player.networkHandler.getBlockDataSendQueueSize(),
					((com.periut.retronetwork.chunk.mixin.server.ConnectionChunkAccessor) player.networkHandler.connection).retronetwork$getSendQueueSize(),
					state.ackActive, state.sent, state.acked);
			}
		}
		mainNanos = workerNanos = vanillaNanos = trackNanos = 0;
		chunks = 0;
		bytes = 0;
		dropped = restarted = redecorated = 0;
		ticks = slowTicks = 0;
		tickSum = tickMax = 0;
	}

	// ------------------------------------------------------------------ format experiment

	private static long fSamples, fFull, fNoLight, fNoSky, fLevel1, fLevel9, fAirCubes, fNanosL1, fNanosL6;

	/** Worker thread. {@code raw} is packet 51's payload: blocks, meta, block light, sky light. */
	static void sampleFormat(byte[] raw, int fullSize) {
		long t0 = System.nanoTime();
		int l1 = deflatedSize(raw, 0, raw.length, 1);
		long t1 = System.nanoTime();
		deflatedSize(raw, 0, raw.length, 6);
		long t2 = System.nanoTime();
		int l9 = deflatedSize(raw, 0, raw.length, 9);
		int noLight = deflatedSize(raw, 0, 32768 + 16384, 6);
		int noSky = deflatedSize(raw, 0, 32768 + 16384 + 16384, 6);
		int air = 0;
		// 16x16x16 cubes that are all air (blocks are x-major, then z, then y: index = x << 11 | z << 7 | y).
		for (int cy = 0; cy < 8; cy++) {
			boolean empty = true;
			for (int xz = 0; xz < 256 && empty; xz++) {
				int base = (xz << 7) | (cy << 4);
				for (int y = 0; y < 16; y++) if (raw[base + y] != 0) { empty = false; break; }
			}
			if (empty) air++;
		}
		synchronized (ChunkStats.class) {
			fSamples++;
			fFull += fullSize;
			fLevel1 += l1;
			fLevel9 += l9;
			fNoLight += noLight;
			fNoSky += noSky;
			fAirCubes += air;
			fNanosL1 += t1 - t0;
			fNanosL6 += t2 - t1;
		}
	}

	private static int deflatedSize(byte[] raw, int off, int len, int level) {
		Deflater d = new Deflater(level);
		try {
			d.setInput(raw, off, len);
			d.finish();
			byte[] out = new byte[len + 1024];
			int n = 0;
			while (!d.finished()) n += d.deflate(out, n, out.length - n);
			return n;
		} finally {
			d.end();
		}
	}

	private static synchronized String formatReport() {
		if (fSamples == 0) return "";
		String s = String.format(" | format over %d chunks: level6 %.0f B, level1 %.0f B (%.2f ms vs %.2f ms), level9 %.0f B,"
				+ " no light %.0f B, no sky light %.0f B, all-air 16^3 cubes %.1f/8",
			fSamples, (double) fFull / fSamples, (double) fLevel1 / fSamples, fNanosL1 / 1e6 / fSamples, fNanosL6 / 1e6 / fSamples,
			(double) fLevel9 / fSamples, (double) fNoLight / fSamples, (double) fNoSky / fSamples, (double) fAirCubes / fSamples);
		fSamples = fFull = fNoLight = fNoSky = fLevel1 = fLevel9 = fAirCubes = fNanosL1 = fNanosL6 = 0;
		return s;
	}
}
