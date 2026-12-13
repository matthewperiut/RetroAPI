package net.minecraft.world.storage;

import java.io.File;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.chunk.storage.ChunkStorage;
import net.minecraft.world.dimension.Dimension;

@Environment(EnvType.CLIENT)
public class EmptyWorldStorage implements WorldStorage {
	@Override
	public WorldProperties loadProperties() {
		return null;
	}

	@Override
	public void checkSessionLock() {
	}

	@Override
	public ChunkStorage getChunkStorage(Dimension dimension) {
		return null;
	}

	@Override
	public void save(WorldProperties properties, List players) {
	}

	@Override
	public void save(WorldProperties properties) {
	}

	@Override
	public File getWorldPropertiesFile(String name) {
		return null;
	}
}
