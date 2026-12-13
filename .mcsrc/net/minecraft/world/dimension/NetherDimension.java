package net.minecraft.world.dimension;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.FixedBiomeSource;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.gen.chunk.NetherChunkGenerator;

public class NetherDimension extends Dimension {
	@Override
	public void initBiomeSource() {
		this.biomeSource = new FixedBiomeSource(Biome.HELL, 1.0, 0.0);
		this.isNether = true;
		this.evaporatesWater = true;
		this.hasCeiling = true;
		this.id = -1;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public Vec3d getFogColor(float timeOfDay, float tickDelta) {
		return Vec3d.createCached(0.2F, 0.03F, 0.03F);
	}

	@Override
	protected void initBrightnessTable() {
		float f = 0.1F;

		for (int i = 0; i <= 15; i++) {
			float g = 1.0F - i / 15.0F;
			this.lightLevelToLuminance[i] = (1.0F - g) / (g * 3.0F + 1.0F) * (1.0F - f) + f;
		}
	}

	@Override
	public ChunkSource createChunkGenerator() {
		return new NetherChunkGenerator(this.world, this.world.getSeed());
	}

	@Override
	public boolean isValidSpawnPoint(int x, int z) {
		int i = this.world.getSpawnBlockId(x, z);
		if (i == Block.BEDROCK.id) {
			return false;
		} else {
			return i == 0 ? false : Block.BLOCKS_OPAQUE[i];
		}
	}

	@Override
	public float getTimeOfDay(long time, float tickDelta) {
		return 0.5F;
	}

	@Override
	public boolean hasWorldSpawn() {
		return false;
	}
}
