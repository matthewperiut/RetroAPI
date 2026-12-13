package net.minecraft.world.biome;

import java.util.Random;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.world.gen.feature.BirchTreeFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.LargeOakTreeFeature;
import net.minecraft.world.gen.feature.OakTreeFeature;

public class ForestBiome extends Biome {
	public ForestBiome() {
		this.spawnablePassive.add(new EntitySpawnGroup(WolfEntity.class, 2));
	}

	@Override
	public Feature getRandomTreeFeature(Random random) {
		if (random.nextInt(5) == 0) {
			return new BirchTreeFeature();
		} else {
			return random.nextInt(3) == 0 ? new LargeOakTreeFeature() : new OakTreeFeature();
		}
	}
}
