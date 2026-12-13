package net.minecraft.world.biome;

import java.util.Random;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.LargeOakTreeFeature;
import net.minecraft.world.gen.feature.OakTreeFeature;

public class RainforestBiome extends Biome {
	@Override
	public Feature getRandomTreeFeature(Random random) {
		return random.nextInt(3) == 0 ? new LargeOakTreeFeature() : new OakTreeFeature();
	}
}
