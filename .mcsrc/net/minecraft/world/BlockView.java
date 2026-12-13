package net.minecraft.world;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.world.biome.source.BiomeSource;
import net.ornithemc.osl.blockstates.impl.world.WorldViewExtensionImpl;

public interface BlockView extends WorldViewExtensionImpl {
	int getBlockId(int x, int y, int z);

	BlockEntity getBlockEntity(int x, int y, int z);

	@Environment(EnvType.CLIENT)
	float getNaturalBrightness(int x, int y, int z, int blockLight);

	@Environment(EnvType.CLIENT)
	float getLuminance(int x, int y, int z);

	int getBlockMeta(int x, int y, int z);

	Material getMaterial(int x, int y, int z);

	@Environment(EnvType.CLIENT)
	boolean isOpaque(int x, int y, int z);

	boolean shouldSuffocate(int x, int y, int z);

	@Environment(EnvType.CLIENT)
	BiomeSource getBiomeSource();
}
