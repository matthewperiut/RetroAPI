package com.periut.retrotweaks.feature.light;

import com.periut.retrotweaks.config.Config;

import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSource;

/**
 * "Chunk Border Light Fix": light work vanilla drops because a chunk next door is not loaded yet, kept
 * on the chunk and queued once all eight of its neighbours are there.
 *
 * <p>Vanilla loses sky light at the edge of the loaded world in two places, and both leave the undersides
 * of overhangs and trees at light 0 for good (flying into new terrain shows them; Beta 1.8 fixed it the
 * same way, by relighting a chunk's columns once its neighbours exist):
 *
 * <ul>
 *   <li>{@code Chunk.populateHeightMap} queues an update for every column whose neighbour stands at a
 *       different height. It runs while the chunk is being generated, before it is in the chunk map, and
 *       {@code World.queueLightUpdate} throws away updates for chunks that are not loaded: every one inside
 *       the new chunk, and every one facing a chunk not generated yet, is lost.</li>
 *   <li>{@code LightUpdate.updateLight} skips any column whose 3x3 block neighbourhood is not loaded, so
 *       light spreading toward the edge stops one column short of it, and nothing ever goes back.</li>
 * </ul>
 *
 * <p>The first is kept as a flag (the chunk's height gaps are redone, {@code Chunk.lightGaps} per column,
 * the same updates vanilla meant to queue); the second as the lowest and highest skipped y per column.
 * Both go on the world's ordinary light queue, so threaded lighting works through them like any other.
 * Neither survives the chunk being unloaded first; vanilla had nothing there either.
 */
public interface PendingLight {

	/**
	 * The chunk cache just got this chunk from its generator. Marked there rather than in
	 * {@code populateHeightMap}, which StationAPI's flattened chunk replaces.
	 */
	void retrotweaks$generated();

	/** Lighting not run for want of neighbours, now waiting on them. */
	boolean retrotweaks$lightPending();

	/** Remembers a column of {@code type} light, {@code minY..maxY}, that {@code LightUpdate} had to skip. */
	void retrotweaks$deferLight(LightType type, int localX, int minY, int maxY, int localZ);

	/** Queues everything kept and forgets it. Only once all eight neighbours are loaded. */
	void retrotweaks$flushLight();

	/** Main thread, a chunk just joined the world: flushes it and any neighbour it completes. */
	static void chunkLoaded(World world, int chunkX, int chunkZ) {
		if (world.isRemote || !Config.BUGFIXES.chunkBorderLightFix) {
			return;
		}
		ChunkSource source = world.getChunkSource();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				int x = chunkX + dx;
				int z = chunkZ + dz;
				if (source.isChunkLoaded(x, z) && source.getChunk(x, z) instanceof PendingLight pending
						&& pending.retrotweaks$lightPending() && surrounded(source, x, z)) {
					pending.retrotweaks$flushLight();
				}
			}
		}
	}

	private static boolean surrounded(ChunkSource source, int chunkX, int chunkZ) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (!source.isChunkLoaded(chunkX + dx, chunkZ + dz)) {
					return false;
				}
			}
		}
		return true;
	}

	static Chunk loadedChunk(World world, int blockX, int blockZ) {
		ChunkSource source = world.getChunkSource();
		return source.isChunkLoaded(blockX >> 4, blockZ >> 4) ? source.getChunk(blockX >> 4, blockZ >> 4) : null;
	}
}
