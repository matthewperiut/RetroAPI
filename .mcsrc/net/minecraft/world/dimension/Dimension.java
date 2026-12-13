package net.minecraft.world.dimension;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.gen.chunk.OverworldChunkGenerator;

public abstract class Dimension {
	public World world;
	public BiomeSource biomeSource;
	public boolean isNether = false;
	public boolean evaporatesWater = false;
	public boolean hasCeiling = false;
	public float[] lightLevelToLuminance = new float[16];
	public int id = 0;
	private float[] backgroundColor = new float[4];

	public final void setWorld(World world) {
		this.world = world;
		this.initBiomeSource();
		this.initBrightnessTable();
	}

	protected void initBrightnessTable() {
		float f = 0.05F;

		for (int i = 0; i <= 15; i++) {
			float g = 1.0F - i / 15.0F;
			this.lightLevelToLuminance[i] = (1.0F - g) / (g * 3.0F + 1.0F) * (1.0F - f) + f;
		}
	}

	protected void initBiomeSource() {
		this.biomeSource = new BiomeSource(this.world);
	}

	public ChunkSource createChunkGenerator() {
		return new OverworldChunkGenerator(this.world, this.world.getSeed());
	}

	public boolean isValidSpawnPoint(int x, int z) {
		int i = this.world.getSpawnBlockId(x, z);
		return i == Block.SAND.id;
	}

	public float getTimeOfDay(long time, float tickDelta) {
		int i = (int)(time % 24000L);
		float f = (i + tickDelta) / 24000.0F - 0.25F;
		if (f < 0.0F) {
			f++;
		}

		if (f > 1.0F) {
			f--;
		}

		float g = f;
		f = 1.0F - (float)((Math.cos(f * Math.PI) + 1.0) / 2.0);
		return g + (f - g) / 3.0F;
	}

	@Environment(EnvType.CLIENT)
	public float[] getBackgroundColor(float timeOfDay, float tickDelta) {
		float f = 0.4F;
		float g = MathHelper.cos(timeOfDay * (float) Math.PI * 2.0F) - 0.0F;
		float h = -0.0F;
		if (g >= h - f && g <= h + f) {
			float i = (g - h) / f * 0.5F + 0.5F;
			float j = 1.0F - (1.0F - MathHelper.sin(i * (float) Math.PI)) * 0.99F;
			j *= j;
			this.backgroundColor[0] = i * 0.3F + 0.7F;
			this.backgroundColor[1] = i * i * 0.7F + 0.2F;
			this.backgroundColor[2] = i * i * 0.0F + 0.2F;
			this.backgroundColor[3] = j;
			return this.backgroundColor;
		} else {
			return null;
		}
	}

	@Environment(EnvType.CLIENT)
	public Vec3d getFogColor(float timeOfDay, float tickDelta) {
		float f = MathHelper.cos(timeOfDay * (float) Math.PI * 2.0F) * 2.0F + 0.5F;
		if (f < 0.0F) {
			f = 0.0F;
		}

		if (f > 1.0F) {
			f = 1.0F;
		}

		float g = 0.7529412F;
		float h = 0.84705883F;
		float i = 1.0F;
		g *= f * 0.94F + 0.06F;
		h *= f * 0.94F + 0.06F;
		i *= f * 0.91F + 0.09F;
		return Vec3d.createCached(g, h, i);
	}

	public boolean hasWorldSpawn() {
		return true;
	}

	public static Dimension fromId(int id) {
		if (id == -1) {
			return new NetherDimension();
		} else if (id == 0) {
			return new OverworldDimension();
		} else {
			return id == 1 ? new SkylandsDimension() : null;
		}
	}

	@Environment(EnvType.CLIENT)
	public float getCloudHeight() {
		return 108.0F;
	}

	@Environment(EnvType.CLIENT)
	public boolean hasGround() {
		return true;
	}
}
