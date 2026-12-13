package net.minecraft.world.biome;

import java.util.Random;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.PineTreeFeature;
import net.minecraft.world.gen.feature.SpruceTreeFeature;

public class TaigaBiome extends Biome {
	public TaigaBiome() {
		this.spawnablePassive.add(new EntitySpawnGroup(WolfEntity.class, 2));
	}

	@Override
	public Feature getRandomTreeFeature(Random random) {
		return random.nextInt(3) == 0 ? new PineTreeFeature() : new SpruceTreeFeature();
	}
}
