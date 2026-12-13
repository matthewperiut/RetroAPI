package net.minecraft.world.chunk.storage;

import java.io.IOException;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public interface ChunkStorage {
	Chunk loadChunk(World world, int chunkX, int chunkZ) throws IOException;

	void saveChunk(World world, Chunk chunk) throws IOException;

	void saveEntities(World world, Chunk chunk);

	void tick();

	void flush();
}
