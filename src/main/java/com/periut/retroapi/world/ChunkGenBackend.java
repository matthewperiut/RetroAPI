package com.periut.retroapi.world;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/**
 * The block-storage strategy behind {@link RetroWorldGen}: how a custom chunk generator builds a chunk and
 * places blocks in it. Chosen ONCE at class load (RetroAPI's vanilla legacy model, or StationAPI's flattened
 * model). Being an interface also keeps the StationAPI-referencing implementation unloaded until it is
 * actually instantiated.
 */
public interface ChunkGenBackend {
	Chunk createChunk(World world, byte[] vanillaBlocks, int chunkX, int chunkZ);

	void setBlock(Chunk chunk, int x, int y, int z, int blockId, int meta);
}
