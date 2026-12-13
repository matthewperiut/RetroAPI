package net.minecraft.server.world;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;

@Environment(EnvType.SERVER)
public interface PlayerSaveHandler {
	void savePlayerData(PlayerEntity player);

	void loadPlayerData(PlayerEntity player);
}
