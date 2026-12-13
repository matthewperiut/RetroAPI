package com.periut.retrotweaks.mixin.world.saving;

import com.periut.retrotweaks.feature.saving.SpreadAutosave;

import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkCache;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;

/** "Spread Autosave" for the singleplayer chunk cache. */
@Mixin(ChunkCache.class)
public abstract class ChunkCacheSpreadSaveMixin implements SpreadAutosave.Host {

	@Shadow private List<Chunk> chunks;

	@Shadow
	private void saveChunk(Chunk chunk) {
		throw new AssertionError();
	}

	@Override
	public int retrotweaks$saveSome(int cursor, long deadline) {
		return SpreadAutosave.saveSome(this.chunks, cursor, deadline, this::saveChunk);
	}
}
