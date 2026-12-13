package net.minecraft.world.biome;

import net.minecraft.entity.LivingEntity;

public class EntitySpawnGroup {
	public Class<? extends LivingEntity> clazz;
	public int amount;

	public EntitySpawnGroup(Class<? extends LivingEntity> clazz, int amount) {
		this.clazz = clazz;
		this.amount = amount;
	}
}
