package net.minecraft.entity.passive;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.EnvironmentInterface;
import net.fabricmc.api.EnvironmentInterfaces;
import net.minecraft.block.Block;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.SpawnableEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

@EnvironmentInterfaces(@EnvironmentInterface(value = EnvType.SERVER, itf = SpawnableEntity.class))
public abstract class AnimalEntity extends MobEntity implements SpawnableEntity {
	public AnimalEntity(World world) {
		super(world);
	}

	@Override
	protected float getPathfindingFavor(int x, int y, int z) {
		return this.world.getBlockId(x, y - 1, z) == Block.GRASS_BLOCK.id ? 10.0F : this.world.getLuminance(x, y, z) - 0.5F;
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
		int i = MathHelper.floor(this.x);
		int j = MathHelper.floor(this.boundingBox.minY);
		int k = MathHelper.floor(this.z);
		return this.world.getBlockId(i, j - 1, k) == Block.GRASS_BLOCK.id && this.world.getBrightness(i, j, k) > 8 && super.canSpawn();
	}

	@Override
	public int getMinAmbientSoundDelay() {
		return 120;
	}
}
