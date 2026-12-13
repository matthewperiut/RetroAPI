package net.minecraft.world.chunk;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.LoadingDisplay;

public interface ChunkSource {
	boolean isChunkLoaded(int x, int z);

	Chunk getChunk(int chunkX, int chunkZ);

	Chunk loadChunk(int chunkX, int chunkZ);

	void decorate(ChunkSource source, int x, int z);

	boolean save(boolean saveEntities, LoadingDisplay display);

	boolean tick();

	boolean canSave();

	@Environment(EnvType.CLIENT)
	String getDebugInfo();
}
