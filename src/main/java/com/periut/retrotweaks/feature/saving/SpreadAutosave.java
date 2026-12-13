package com.periut.retrotweaks.feature.saving;

import com.periut.retrotweaks.config.Config;

import net.minecraft.world.chunk.Chunk;

import java.util.List;

/**
 * "Spread Autosave": the periodic save no longer does all its chunks in one tick. The tick that is due
 * saves the level (level.dat, map data, mods' world-save hooks); the dirty chunks follow a few per tick,
 * within {@link #BUDGET_NANOS} of main-thread time, until the pass has been through every loaded chunk.
 * With "Background Saving" a chunk costs only its NBT build, so a pass of a few hundred chunks
 * finishes in well under a second.
 *
 * <p>Unlike vanilla, which stops after 24 chunks per autosave (the rest wait for unload or the next
 * pass), a pass saves every changed chunk, so a crash loses at most one interval of block changes.
 * Explicit saves ({@code save-all}, stop, quit) still save everything at once, as vanilla does.
 */
public final class SpreadAutosave {

	/** Main-thread time per tick for chunk saves; at least one chunk is saved per tick. */
	public static final long BUDGET_NANOS = 2_000_000L;

	/** Implemented by the chunk cache mixins (singleplayer and dedicated server). */
	public interface Host {
		/**
		 * Saves due chunks from {@code cursor} on until {@code deadline}.
		 *
		 * @return the cursor to resume from next tick, or -1 when the pass is finished
		 */
		int retrotweaks$saveSome(int cursor, long deadline);
	}

	public static int chunksSaved;
	public static long chunkNanos;

	private SpreadAutosave() {}

	public static boolean enabled() {
		return Boolean.TRUE.equals(Config.SYSTEM.spreadAutosave);
	}

	/**
	 * Unchanged chunks that only hold entities: vanilla's rule re-saves them every 600 ticks, but its
	 * 24-chunk cap meant few ever were. A pass that honoured the rule for every loaded chunk would rewrite
	 * most of the world every interval for mobs that moved; these get re-saved every 5 minutes instead
	 * (and on unload, as always). Changed chunks are saved every pass.
	 */
	public static final long ENTITY_RESAVE_TICKS = 6000L;

	static boolean due(Chunk chunk) {
		if (!chunk.shouldSave(false)) {
			return false;
		}
		return chunk.dirty || chunk.world.getTime() >= chunk.lastSaveTime + ENTITY_RESAVE_TICKS;
	}

	/** Shared loop; {@code saver} is the cache's private {@code saveChunk}. */
	public static int saveSome(List<Chunk> chunks, int cursor, long deadline, java.util.function.Consumer<Chunk> saver) {
		long start = System.nanoTime();
		int saved = 0;
		try {
			while (cursor < chunks.size()) {
				Chunk chunk = chunks.get(cursor++);
				if (due(chunk)) {
					saver.accept(chunk);
					chunk.dirty = false;
					saved++;
					if (System.nanoTime() >= deadline) {
						return cursor < chunks.size() ? cursor : -1;
					}
				}
			}
			return -1;
		} finally {
			chunksSaved += saved;
			chunkNanos += System.nanoTime() - start;
		}
	}
}
