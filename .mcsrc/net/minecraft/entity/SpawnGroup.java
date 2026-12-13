package net.minecraft.entity;

import net.minecraft.block.material.Material;
import net.minecraft.entity.passive.AnimalEntity;

public enum SpawnGroup {
	MONSTER(Monster.class, 70, Material.AIR, false),
	CREATURE(AnimalEntity.class, 15, Material.AIR, true),
	WATER_CREATURE(WaterCreatureEntity.class, 5, Material.WATER, true);

	private final Class<?> creatureClass;
	private final int capacity;
	private final Material spawnMaterial;
	private final boolean peaceful;

	SpawnGroup(Class<?> creatureClass, int spawnCap, Material spawnMaterial, boolean peaceful) {
		this.creatureClass = creatureClass;
		this.capacity = spawnCap;
		this.spawnMaterial = spawnMaterial;
		this.peaceful = (boolean)peaceful;
	}

	public Class<?> getCreatureClass() {
		return this.creatureClass;
	}

	public int getCapacity() {
		return this.capacity;
	}

	public Material getSpawnMaterial() {
		return this.spawnMaterial;
	}

	public boolean isPeaceful() {
		return this.peaceful;
	}
}
