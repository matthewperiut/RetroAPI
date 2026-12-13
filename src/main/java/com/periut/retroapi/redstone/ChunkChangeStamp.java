package com.periut.retroapi.redstone;

/** Internal: the change stamp {@link RetroRedstone} keeps on every chunk ({@code mixin.redstone.ChunkChangeStampMixin}). */
public interface ChunkChangeStamp {
	long retroapi$changeStamp();

	void retroapi$bumpChangeStamp();
}
