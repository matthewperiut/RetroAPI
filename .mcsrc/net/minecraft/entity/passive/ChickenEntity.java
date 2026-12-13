package net.minecraft.entity.passive;

import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

public class ChickenEntity extends AnimalEntity {
	public boolean unused = false;
	public float flapProgress = 0.0F;
	public float maxWingDeviation = 0.0F;
	public float prevMaxWingDeviation;
	public float prevFlapProgress;
	public float flapSpeed = 1.0F;
	public int eggLayTime;

	public ChickenEntity(World world) {
		super(world);
		this.texture = "/mob/chicken.png";
		this.setBoundingBoxSpacing(0.3F, 0.4F);
		this.health = 4;
		this.eggLayTime = this.random.nextInt(6000) + 6000;
	}

	@Override
	public void tickMovement() {
		super.tickMovement();
		this.prevFlapProgress = this.flapProgress;
		this.prevMaxWingDeviation = this.maxWingDeviation;
		this.maxWingDeviation = (float)(this.maxWingDeviation + (this.onGround ? -1 : 4) * 0.3);
		if (this.maxWingDeviation < 0.0F) {
			this.maxWingDeviation = 0.0F;
		}

		if (this.maxWingDeviation > 1.0F) {
			this.maxWingDeviation = 1.0F;
		}

		if (!this.onGround && this.flapSpeed < 1.0F) {
			this.flapSpeed = 1.0F;
		}

		this.flapSpeed = (float)(this.flapSpeed * 0.9);
		if (!this.onGround && this.velocityY < 0.0) {
			this.velocityY *= 0.6;
		}

		this.flapProgress = this.flapProgress + this.flapSpeed * 2.0F;
		if (!this.world.isRemote && --this.eggLayTime <= 0) {
			this.world.playSound(this, "mob.chickenplop", 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
			this.dropItem(Item.EGG.id, 1);
			this.eggLayTime = this.random.nextInt(6000) + 6000;
		}
	}

	@Override
	protected void onLanding(float fallDistance) {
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
	protected String getRandomSound() {
		return "mob.chicken";
	}

	@Override
	protected String getHurtSound() {
		return "mob.chickenhurt";
	}

	@Override
	protected String getDeathSound() {
		return "mob.chickenhurt";
	}

	@Override
	protected int getDroppedItemId() {
		return Item.FEATHER.id;
	}
}
