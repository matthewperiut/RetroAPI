package net.minecraft.world.storage;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.LoadingDisplay;
import net.minecraft.world.WorldProperties;

public interface WorldStorageSource {
	@Environment(EnvType.CLIENT)
	String getName();

	@Environment(EnvType.CLIENT)
	WorldStorage get(String saveName, boolean createPlayerDataDir);

	@Environment(EnvType.CLIENT)
	List<WorldSaveInfo> getAll();

	@Environment(EnvType.CLIENT)
	void flush();

	@Environment(EnvType.CLIENT)
	WorldProperties getProperties(String saveName);

	@Environment(EnvType.CLIENT)
	void delete(String saveName);

	@Environment(EnvType.CLIENT)
	void rename(String saveName, String newName);

	boolean needsConversion(String saveName);

	boolean convert(String saveName, LoadingDisplay display);
}
