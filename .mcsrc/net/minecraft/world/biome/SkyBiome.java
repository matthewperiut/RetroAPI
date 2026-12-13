package net.minecraft.world.biome;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.passive.ChickenEntity;

public class SkyBiome extends Biome {
	public SkyBiome() {
		this.spawnableMonsters.clear();
		this.spawnablePassive.clear();
		this.spawnableWaterCreatures.clear();
		this.spawnablePassive.add(new EntitySpawnGroup(ChickenEntity.class, 10));
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getSkyColor(float temperature) {
		return 12632319;
	}
}
