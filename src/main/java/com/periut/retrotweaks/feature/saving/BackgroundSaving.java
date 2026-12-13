package com.periut.retrotweaks.feature.saving;

import com.periut.retroapi.storage.SidecarIo;
import com.periut.retroapi.storage.SidecarManager;
import com.periut.retrotweaks.RetroTweaks;
import com.periut.retrotweaks.config.Config;

import net.minecraft.world.chunk.storage.RegionFile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.zip.Deflater;

/**
 * "Background Saving": chunk saves cost the main thread only the NBT build; compression and the region
 * file write happen on RetroAPI's save I/O thread ({@link SidecarIo}).
 *
 * <p><b>Main thread:</b> {@code RegionChunkStorage.saveChunk} builds the chunk NBT as always (RetroAPI's
 * sidecar hooks included) and writes it, uncompressed, into a {@link PendingChunkStream}. Closing the
 * stream parks the bytes in the region file's pending slot for that chunk and queues the write.
 *
 * <p><b>Reads see pending saves:</b> until the write is on disk, {@code RegionFile.getChunkInputStream}
 * and {@code hasChunkData} answer from the pending slot, so a chunk unloaded and loaded again at once
 * never reads its older copy. A newer save of the same chunk replaces the slot, and the older queued
 * write then skips itself.
 *
 * <p><b>One queue, sidecar first:</b> the writes share the RetroAPI sidecar's single FIFO thread, and each
 * is held until the next sidecar snapshot is queued ({@link SidecarIo#executeAfterSnapshot}), so on disk a
 * sidecar is never older than the chunks it describes. Snapshots come with every autosave and, for chunks
 * saved on unload, once {@link #HOLD_MAX} are waiting or the oldest is {@link #HOLD_NANOS} old. Every
 * explicit save ({@code save-all}, server stop, singleplayer quit) snapshots and waits for the disk
 * ({@link #flushAll}); a JVM shutdown hook catches the rest.
 *
 * <p><b>Crash safety:</b> the write is copy-on-write within the region file: the new copy goes to free
 * sectors, then the 4-byte header entry is switched to it, and only then are the old sectors released.
 * A process killed at any point leaves the header naming one complete copy, old or new. (Vanilla rewrites
 * a chunk in place, and when it moves one it points the header at sectors it has not written yet.)
 * The file format is unchanged, so worlds stay readable by vanilla and by older versions.
 */
public final class BackgroundSaving {

	/** Implemented by {@code RegionFileMixin}. */
	public interface Region {
		AtomicReferenceArray<byte[]> retrotweaks$pending();

		RandomAccessFile retrotweaks$file();

		int[] retrotweaks$chunkBlockInfo();

		int[] retrotweaks$chunkSaveTimes();

		ArrayList<Boolean> retrotweaks$blockEmptyFlags();

		void retrotweaks$addBytesWritten(int bytes);
	}

	/** Queued chunk writes not yet on disk. */
	private static final AtomicInteger QUEUED = new AtomicInteger();

	/** Diagnostics for {@code -Dretrotweaks.saveLog}. */
	public static final AtomicLong IO_NANOS = new AtomicLong();
	public static final AtomicInteger IO_CHUNKS = new AtomicInteger();
	public static final AtomicInteger IO_SKIPPED = new AtomicInteger();

	public static final boolean LOG = Boolean.getBoolean("retrotweaks.saveLog");

	private static final ThreadLocal<Deflater> DEFLATER = ThreadLocal.withInitial(Deflater::new);

	private BackgroundSaving() {}

	public static boolean enabled() {
		return Boolean.TRUE.equals(Config.SYSTEM.backgroundSaving);
	}

	/** Chunk writes queued but not yet on disk. */
	public static int queued() {
		return QUEUED.get();
	}

	/**
	 * Snapshot the RetroAPI sidecars (which releases the chunk writes held for them) and block until
	 * everything queued is on disk. Main thread only.
	 */
	public static void flushAll() {
		SidecarManager.saveAll();
		SidecarIo.drain();
	}

	/**
	 * Chunk writes wait for a sidecar snapshot at most this long or this many (about 20 MB of chunk NBT),
	 * then one is taken. A snapshot costs the main thread well under a millisecond, the I/O thread a gzip
	 * of every region sidecar that changed.
	 */
	private static final long HOLD_NANOS = 5_000_000_000L;
	private static final int HOLD_MAX = 256;

	/** Per tick: take a sidecar snapshot early once enough chunk writes are held for one. */
	public static boolean commitIfDue() {
		int held = SidecarIo.held();
		if (held > 0 && (held >= HOLD_MAX || System.nanoTime() - SidecarIo.heldSince() >= HOLD_NANOS)) {
			SidecarManager.saveAll();
			return true;
		}
		return false;
	}

	/** Collects one chunk's uncompressed NBT; {@code close()} hands it to the I/O thread. */
	public static final class PendingChunkStream extends ByteArrayOutputStream {
		private final RegionFile region;
		private final int localX;
		private final int localZ;
		private boolean closed;

		public PendingChunkStream(RegionFile region, int localX, int localZ) {
			super(96 * 1024);
			this.region = region;
			this.localX = localX;
			this.localZ = localZ;
		}

		@Override
		public void close() {
			if (this.closed) {
				return;
			}
			this.closed = true;
			submit(this.region, this.localX, this.localZ, this.toByteArray());
		}
	}

	static void submit(RegionFile region, int localX, int localZ, byte[] raw) {
		Region r = (Region) region;
		AtomicReferenceArray<byte[]> slots = r.retrotweaks$pending();
		int index = localX + localZ * 32;
		slots.set(index, raw);
		QUEUED.incrementAndGet();
		// The task holds the RegionFile strongly, so RegionIo's soft reference to it cannot be cleared
		// (and a second instance opened on the same file) while a write is still queued. It runs after
		// the next RetroAPI sidecar snapshot, which already holds this chunk's sidecar entry.
		SidecarIo.executeAfterSnapshot(() -> {
			try {
				if (slots.get(index) != raw) {
					IO_SKIPPED.incrementAndGet();
					return; // a newer save of this chunk is queued behind us
				}
				long start = System.nanoTime();
				byte[] compressed = deflate(raw);
				synchronized (region) {
					writeCopyOnWrite(r, localX, localZ, compressed);
					// Under the region's lock, which getChunkInputStream also holds: a reader sees either
					// the pending bytes or the finished write, never neither.
					slots.compareAndSet(index, raw, null);
				}
				IO_NANOS.addAndGet(System.nanoTime() - start);
				IO_CHUNKS.incrementAndGet();
			} catch (Throwable t) {
				RetroTweaks.LOGGER.error("Background save of chunk [{}, {}] in {} failed", localX, localZ, region, t);
				slots.compareAndSet(index, raw, null);
			} finally {
				QUEUED.decrementAndGet();
			}
		});
	}

	// ------------------------------------------------------------------ level.dat and player files

	/** Player files queued but not yet written, by file: a quick re-login reads these. */
	private static final java.util.concurrent.ConcurrentHashMap<File, byte[]> PENDING_PLAYERS = new java.util.concurrent.ConcurrentHashMap<>();

	/**
	 * level.dat written the way vanilla does it (level.dat_new, previous copy kept as level.dat_old), but
	 * without a moment where level.dat is missing: the old file is copied, not renamed, and the new one
	 * replaces it atomically.
	 */
	public static void queueLevelDat(File worldDir, byte[] raw) {
		SidecarIo.execute(() -> {
			try {
				File current = new File(worldDir, "level.dat");
				File fresh = new File(worldDir, "level.dat_new");
				File old = new File(worldDir, "level.dat_old");
				try (java.util.zip.GZIPOutputStream gz = new java.util.zip.GZIPOutputStream(new java.io.FileOutputStream(fresh))) {
					gz.write(raw);
				}
				if (current.exists()) {
					Files.copy(current.toPath(), old.toPath(), StandardCopyOption.REPLACE_EXISTING);
				}
				move(fresh, current);
			} catch (Throwable t) {
				RetroTweaks.LOGGER.error("Background save of level.dat in {} failed", worldDir, t);
			}
		});
	}

	/** A player's file, gzipped NBT like vanilla's; readable through {@link #pendingPlayer} until written. */
	public static void queuePlayer(File file, byte[] raw) {
		PENDING_PLAYERS.put(file, raw);
		SidecarIo.execute(() -> {
			try {
				SidecarIo.writeNow(file, raw);
			} finally {
				PENDING_PLAYERS.remove(file, raw);
			}
		});
	}

	/** The newest queued save of this player file, or null. */
	public static byte[] pendingPlayer(File file) {
		return PENDING_PLAYERS.get(file);
	}

	private static void move(File from, File to) throws IOException {
		try {
			Files.move(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
		}
	}

	/** zlib, like vanilla's {@code DeflaterOutputStream} (compression type 2, default level). */
	private static byte[] deflate(byte[] raw) {
		Deflater deflater = DEFLATER.get();
		deflater.reset();
		deflater.setInput(raw);
		deflater.finish();
		ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(4096, raw.length / 4));
		byte[] buf = new byte[16384];
		while (!deflater.finished()) {
			int n = deflater.deflate(buf);
			out.write(buf, 0, n);
		}
		return out.toByteArray();
	}

	/**
	 * Vanilla's sector layout and header, written copy-on-write. Caller holds the region's monitor
	 * (the same lock vanilla's synchronized writes and reads take).
	 */
	private static void writeCopyOnWrite(Region r, int localX, int localZ, byte[] data) throws IOException {
		int index = localX + localZ * 32;
		int length = data.length;
		int sectorsNeeded = (length + 5) / 4096 + 1;
		if (sectorsNeeded >= 256) {
			// Vanilla silently drops these too (a region entry counts sectors in one byte).
			RetroTweaks.LOGGER.warn("Chunk [{}, {}] is {} bytes compressed, over the region format's 1 MB limit: not saved", localX, localZ, length);
			return;
		}
		RandomAccessFile file = r.retrotweaks$file();
		int[] info = r.retrotweaks$chunkBlockInfo();
		ArrayList<Boolean> free = r.retrotweaks$blockEmptyFlags();
		int old = info[index];
		int oldStart = old >> 8;
		int oldCount = old & 0xFF;

		// First run of free sectors long enough; the chunk's current sectors stay taken until the end.
		int start = -1;
		int run = 0;
		for (int i = 2; i < free.size(); i++) {
			if (free.get(i)) {
				if (++run == sectorsNeeded) {
					start = i - sectorsNeeded + 1;
					break;
				}
			} else {
				run = 0;
			}
		}

		byte[] sector;
		if (start < 0) {
			// Grow: one padded write at the end of the file.
			start = free.size();
			sector = new byte[sectorsNeeded * 4096];
			r.retrotweaks$addBytesWritten(sectorsNeeded * 4096);
		} else {
			sector = new byte[length + 5];
		}
		sector[0] = (byte) ((length + 1) >>> 24);
		sector[1] = (byte) ((length + 1) >>> 16);
		sector[2] = (byte) ((length + 1) >>> 8);
		sector[3] = (byte) (length + 1);
		sector[4] = 2;
		System.arraycopy(data, 0, sector, 5, length);
		file.seek((long) start * 4096L);
		file.write(sector);
		while (free.size() < start + sectorsNeeded) {
			free.add(false);
		}
		for (int i = 0; i < sectorsNeeded; i++) {
			free.set(start + i, false);
		}

		// Switch the header to the new copy: one 4-byte write.
		int entry = start << 8 | sectorsNeeded;
		file.seek(index * 4L);
		file.write(intBytes(entry));
		info[index] = entry;

		// Only now is the old copy unreferenced.
		if (old != 0 && oldStart >= 2) {
			for (int i = 0; i < oldCount && oldStart + i < free.size(); i++) {
				free.set(oldStart + i, true);
			}
		}

		int seconds = (int) (System.currentTimeMillis() / 1000L);
		file.seek(4096L + index * 4L);
		file.write(intBytes(seconds));
		r.retrotweaks$chunkSaveTimes()[index] = seconds;
	}

	private static byte[] intBytes(int v) {
		return new byte[]{(byte) (v >>> 24), (byte) (v >>> 16), (byte) (v >>> 8), (byte) v};
	}
}
