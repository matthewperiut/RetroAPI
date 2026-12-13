package net.minecraft.world.dimension;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.FixedBiomeSource;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.gen.chunk.SkyChunkGenerator;

public class SkylandsDimension extends Dimension {
	@Override
	public void initBiomeSource() {
		this.biomeSource = new FixedBiomeSource(Biome.SKY, 0.5, 0.0);
		this.id = 1;
	}

	@Override
	public ChunkSource createChunkGenerator() {
		return new SkyChunkGenerator(this.world, this.world.getSeed());
	}

	@Override
	public float getTimeOfDay(long time, float tickDelta) {
		return 0.0F;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float[] getBackgroundColor(float timeOfDay, float tickDelta) {
		return null;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public Vec3d getFogColor(float timeOfDay, float tickDelta) {
		int i3 = 8421536;
		float f = MathHelper.cos(timeOfDay * (float) Math.PI * 2.0F) * 2.0F + 0.5F;
		if (f < 0.0F) {
			f = 0.0F;
		}

		if (f > 1.0F) {
			f = 1.0F;
		}

		float g = (i3 >> 16 & 0xFF) / 255.0F;
		float h = (i3 >> 8 & 0xFF) / 255.0F;
		float i7 = (i3 & 0xFF) / 255.0F;
		g *= f * 0.94F + 0.06F;
		h *= f * 0.94F + 0.06F;
		i7 *= f * 0.91F + 0.09F;
		return Vec3d.createCached(g, h, i7);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean hasGround() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getCloudHeight() {
		return 8.0F;
	}

	@Override
	public boolean isValidSpawnPoint(int x, int z) {
		int i = this.world.getSpawnBlockId(x, z);
		return i == 0 ? false : Block.BLOCKS[i].material.blocksMovement();
	}
}
