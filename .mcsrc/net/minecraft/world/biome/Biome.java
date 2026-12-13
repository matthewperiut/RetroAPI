package net.minecraft.world.biome;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.SquidEntity;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.LargeOakTreeFeature;
import net.minecraft.world.gen.feature.OakTreeFeature;

public class Biome {
	public static final Biome RAINFOREST = new RainforestBiome().setGrassColor(588342).setName("Rainforest").setFoliageColor(2094168);
	public static final Biome SWAMPLAND = new SwamplandBiome().setGrassColor(522674).setName("Swampland").setFoliageColor(9154376);
	public static final Biome SEASONAL_FOREST = new Biome().setGrassColor(10215459).setName("Seasonal Forest");
	public static final Biome FOREST = new ForestBiome().setGrassColor(353825).setName("Forest").setFoliageColor(5159473);
	public static final Biome SAVANNA = new BasicBiome().setGrassColor(14278691).setName("Savanna");
	public static final Biome SHRUBLAND = new Biome().setGrassColor(10595616).setName("Shrubland");
	public static final Biome TAIGA = new TaigaBiome().setGrassColor(3060051).setName("Taiga").enableSnow().setFoliageColor(8107825);
	public static final Biome DESERT = new BasicBiome().setGrassColor(16421912).setName("Desert").disableRain();
	public static final Biome PLAINS = new BasicBiome().setGrassColor(16767248).setName("Plains");
	public static final Biome ICE_DESERT = new BasicBiome().setGrassColor(16772499).setName("Ice Desert").enableSnow().disableRain().setFoliageColor(12899129);
	public static final Biome TUNDRA = new Biome().setGrassColor(5762041).setName("Tundra").enableSnow().setFoliageColor(12899129);
	public static final Biome HELL = new HellBiome().setGrassColor(16711680).setName("Hell").disableRain();
	public static final Biome SKY = new SkyBiome().setGrassColor(8421631).setName("Sky").disableRain();
	public String name;
	public int grassColor;
	public byte topBlockId = (byte)Block.GRASS_BLOCK.id;
	public byte soilBlockId = (byte)Block.DIRT.id;
	public int foliageColor = 5169201;
	protected List<EntitySpawnGroup> spawnableMonsters = new ArrayList<>();
	protected List<EntitySpawnGroup> spawnablePassive = new ArrayList<>();
	protected List<EntitySpawnGroup> spawnableWaterCreatures = new ArrayList<>();
	public boolean hasSnow;
	public boolean hasRain = true;
	private static Biome[] BIOMES = new Biome[4096];

	protected Biome() {
		this.spawnableMonsters.add(new EntitySpawnGroup(SpiderEntity.class, 10));
		this.spawnableMonsters.add(new EntitySpawnGroup(ZombieEntity.class, 10));
		this.spawnableMonsters.add(new EntitySpawnGroup(SkeletonEntity.class, 10));
		this.spawnableMonsters.add(new EntitySpawnGroup(CreeperEntity.class, 10));
		this.spawnableMonsters.add(new EntitySpawnGroup(SlimeEntity.class, 10));
		this.spawnablePassive.add(new EntitySpawnGroup(SheepEntity.class, 12));
		this.spawnablePassive.add(new EntitySpawnGroup(PigEntity.class, 10));
		this.spawnablePassive.add(new EntitySpawnGroup(ChickenEntity.class, 10));
		this.spawnablePassive.add(new EntitySpawnGroup(CowEntity.class, 8));
		this.spawnableWaterCreatures.add(new EntitySpawnGroup(SquidEntity.class, 10));
	}

	private Biome disableRain() {
		this.hasRain = false;
		return this;
	}

	public static void init() {
		for (int i = 0; i < 64; i++) {
			for (int j = 0; j < 64; j++) {
				BIOMES[i + j * 64] = locateBiome(i / 63.0F, j / 63.0F);
			}
		}

		DESERT.topBlockId = DESERT.soilBlockId = (byte)Block.SAND.id;
		ICE_DESERT.topBlockId = ICE_DESERT.soilBlockId = (byte)Block.SAND.id;
	}

	public Feature getRandomTreeFeature(Random random) {
		return random.nextInt(10) == 0 ? new LargeOakTreeFeature() : new OakTreeFeature();
	}

	protected Biome enableSnow() {
		this.hasSnow = true;
		return this;
	}

	protected Biome setName(String name) {
		this.name = name;
		return this;
	}

	protected Biome setFoliageColor(int foliageColor) {
		this.foliageColor = foliageColor;
		return this;
	}

	protected Biome setGrassColor(int grassColor) {
		this.grassColor = grassColor;
		return this;
	}

	public static Biome getBiome(double temperature, double downfall) {
		int i = (int)(temperature * 63.0);
		int j = (int)(downfall * 63.0);
		return BIOMES[i + j * 64];
	}

	public static Biome locateBiome(float temperature, float downfall) {
		downfall *= temperature;
		if (temperature < 0.1F) {
			return TUNDRA;
		}

		if (downfall < 0.2F) {
			if (temperature < 0.5F) {
				return TUNDRA;
			} else {
				return temperature < 0.95F ? SAVANNA : DESERT;
			}
		} else if (downfall > 0.5F && temperature < 0.7F) {
			return SWAMPLAND;
		} else if (temperature < 0.5F) {
			return TAIGA;
		} else if (temperature < 0.97F) {
			return downfall < 0.35F ? SHRUBLAND : FOREST;
		} else if (downfall < 0.45F) {
			return PLAINS;
		} else {
			return downfall < 0.9F ? SEASONAL_FOREST : RAINFOREST;
		}
	}

	@Environment(EnvType.CLIENT)
	public int getSkyColor(float temperature) {
		temperature /= 3.0F;
		if (temperature < -1.0F) {
			temperature = -1.0F;
		}

		if (temperature > 1.0F) {
			temperature = 1.0F;
		}

		return Color.getHSBColor(0.62222224F - temperature * 0.05F, 0.5F + temperature * 0.1F, 1.0F).getRGB();
	}

	public List<EntitySpawnGroup> getSpawnableEntities(SpawnGroup group) {
		if (group == SpawnGroup.MONSTER) {
			return this.spawnableMonsters;
		} else if (group == SpawnGroup.CREATURE) {
			return this.spawnablePassive;
		} else {
			return group == SpawnGroup.WATER_CREATURE ? this.spawnableWaterCreatures : null;
		}
	}

	public boolean canSnow() {
		return this.hasSnow;
	}

	public boolean canRain() {
		return this.hasSnow ? false : this.hasRain;
	}

	static {
		init();
	}
}
