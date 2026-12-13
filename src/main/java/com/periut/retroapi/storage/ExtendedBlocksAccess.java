package com.periut.retroapi.storage;

public interface ExtendedBlocksAccess {
	ChunkExtendedBlocks retroapi$getExtendedBlocks();

	/**
	 * Raises the height map over any light-blocking modded block it lies below, and redoes the sky light of
	 * those columns. Repairs chunks saved before vanilla's height map update was made aware of modded blocks.
	 */
	default void retroapi$repairExtendedHeight() {}

	/** Removes block entities whose own position is not the map slot they sit in (moved objects left behind). */
	default void retroapi$dropStaleBlockEntities() {}
}
