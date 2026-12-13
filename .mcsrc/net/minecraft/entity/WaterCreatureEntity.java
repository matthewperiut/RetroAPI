package net.minecraft.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.EnvironmentInterface;
import net.fabricmc.api.EnvironmentInterfaces;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

@EnvironmentInterfaces(@EnvironmentInterface(value = EnvType.SERVER, itf = SpawnableEntity.class))
public class WaterCreatureEntity extends MobEntity implements SpawnableEntity {
	public WaterCreatureEntity(World world) {
		super(world);
	}

	@Override
	public boolean canBreatheInWater() {
		return true;
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
	}

	@Override
	public boolean canSpawn() {
		return this.world.canSpawnEntity(this.boundingBox);
	}

	@Override
	public int getMinAmbientSoundDelay() {
		return 120;
	}
}
