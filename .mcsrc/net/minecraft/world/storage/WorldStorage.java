package net.minecraft.world.storage;

import java.io.File;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.PlayerSaveHandler;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.chunk.storage.ChunkStorage;
import net.minecraft.world.dimension.Dimension;

public interface WorldStorage {
	WorldProperties loadProperties();

	void checkSessionLock();

	ChunkStorage getChunkStorage(Dimension dimension);

	void save(WorldProperties properties, List<PlayerEntity> players);

	void save(WorldProperties properties);

	@Environment(EnvType.SERVER)
	PlayerSaveHandler getPlayerSaveHandler();

	@Environment(EnvType.SERVER)
	void forceSave();

	File getWorldPropertiesFile(String name);
}
