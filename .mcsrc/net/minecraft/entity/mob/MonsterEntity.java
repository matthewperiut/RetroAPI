package net.minecraft.entity.mob;

import net.minecraft.entity.Entity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

public class MonsterEntity extends MobEntity implements Monster {
	protected int attackDamage = 2;

	public MonsterEntity(World world) {
		super(world);
		this.health = 20;
	}

	@Override
	public void tickMovement() {
		float f = this.getBrightnessAtEyes(1.0F);
		if (f > 0.5F) {
			this.despawnCounter += 2;
		}

		super.tickMovement();
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.world.isRemote && this.world.difficulty == 0) {
			this.markDead();
		}
	}

	@Override
	protected Entity getTargetInRange() {
		PlayerEntity playerEntity = this.world.getClosestPlayer(this, 16.0);
		return playerEntity != null && this.canSee(playerEntity) ? playerEntity : null;
	}

	@Override
	public boolean damage(Entity damageSource, int amount) {
		if (super.damage(damageSource, amount)) {
			if (this.passenger != damageSource && this.vehicle != damageSource) {
				if (damageSource != this) {
					this.target = damageSource;
				}

				return true;
			} else {
				return true;
			}
		} else {
			return false;
		}
	}

	@Override
	protected void attack(Entity other, float distance) {
		if (this.attackCooldown <= 0 && distance < 2.0F && other.boundingBox.maxY > this.boundingBox.minY && other.boundingBox.minY < this.boundingBox.maxY) {
			this.attackCooldown = 20;
			other.damage(this, this.attackDamage);
		}
	}

	@Override
	protected float getPathfindingFavor(int x, int y, int z) {
		return 0.5F - this.world.getLuminance(x, y, z);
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
		if (this.world.getBrightness(LightType.SKY, i, j, k) > this.random.nextInt(32)) {
			return false;
		}

		int l = this.world.getLightLevel(i, j, k);
		if (this.world.isThundering()) {
			int m = this.world.ambientDarkness;
			this.world.ambientDarkness = 10;
			l = this.world.getLightLevel(i, j, k);
			this.world.ambientDarkness = m;
		}

		return l <= this.random.nextInt(8) && super.canSpawn();
	}
}
