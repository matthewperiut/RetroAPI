package net.minecraft.entity.mob;

import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class SpiderEntity extends MonsterEntity {
	public SpiderEntity(World world) {
		super(world);
		this.texture = "/mob/spider.png";
		this.setBoundingBoxSpacing(1.4F, 0.9F);
		this.movementSpeed = 0.8F;
	}

	@Override
	public double getPassengerRidingHeight() {
		return this.height * 0.75 - 0.5;
	}

	@Override
	protected boolean bypassesSteppingEffects() {
		return false;
	}

	@Override
	protected Entity getTargetInRange() {
		float f = this.getBrightnessAtEyes(1.0F);
		if (f < 0.5F) {
			double d = 16.0;
			return this.world.getClosestPlayer(this, d);
		} else {
			return null;
		}
	}

	@Override
	protected String getRandomSound() {
		return "mob.spider";
	}

	@Override
	protected String getHurtSound() {
		return "mob.spider";
	}

	@Override
	protected String getDeathSound() {
		return "mob.spiderdeath";
	}

	@Override
	protected void attack(Entity other, float distance) {
		float f = this.getBrightnessAtEyes(1.0F);
		if (f > 0.5F && this.random.nextInt(100) == 0) {
			this.target = null;
		} else {
			if (!(distance > 2.0F) || !(distance < 6.0F) || this.random.nextInt(10) != 0) {
				super.attack(other, distance);
			} else if (this.onGround) {
				double d = other.x - this.x;
				double e = other.z - this.z;
				float g = MathHelper.sqrt(d * d + e * e);
				this.velocityX = d / g * 0.5 * 0.8F + this.velocityX * 0.2F;
				this.velocityZ = e / g * 0.5 * 0.8F + this.velocityZ * 0.2F;
				this.velocityY = 0.4F;
			}
		}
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
	protected int getDroppedItemId() {
		return Item.STRING.id;
	}

	@Override
	public boolean isOnLadder() {
		return this.horizontalCollision;
	}
}
