package com.periut.retroapi.network;

import com.periut.retroapi.storage.ChunkExtendedBlocks;
import java.util.Map;

public interface WorldChunkPacketAccess {
	int retroapi$getExtCount();
	int[] retroapi$getExtIndices();
	int[] retroapi$getExtBlockIds();
	int[] retroapi$getExtMeta();
	/** Secondary-meta entries (positions and bits 4-11 values), parallel arrays; may be null. */
	int[] retroapi$getXmetaPositions();
	int[] retroapi$getXmetaValues();
	/**
	 * Auxiliary per-position data ({@link com.periut.retroapi.storage.RetroBlockData}), keyed by
	 * data-type id then position. May be null when the chunk carries none.
	 */
	Map<String, Map<Integer, Integer>> retroapi$getBlockData();
	void retroapi$populateExtended(ChunkExtendedBlocks extended);
	/** Whether {@link #retroapi$populateExtended} already ran (possibly finding nothing): the send path leaves it alone. */
	boolean retroapi$isExtendedPopulated();
}
