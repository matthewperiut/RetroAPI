package net.minecraft.entity.passive;

import net.minecraft.block.material.Material;
import net.minecraft.entity.WaterCreatureEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class SquidEntity extends WaterCreatureEntity {
	public float tiltAngle = 0.0F;
	public float lastTiltAngle = 0.0F;
	public float rollAngle = 0.0F;
	public float lastRollAngle = 0.0F;
	public float thrustTimer = 0.0F;
	public float lastThrustTimer = 0.0F;
	public float tentacleAngle = 0.0F;
	public float lastTentacleAngle = 0.0F;
	private float swimVelocityScale = 0.0F;
	private float thrustTimerSpeed = 0.0F;
	private float turningSpeed = 0.0F;
	private float swimX = 0.0F;
	private float swimY = 0.0F;
	private float swimZ = 0.0F;

	public SquidEntity(World world) {
		super(world);
		this.texture = "/mob/squid.png";
		this.setBoundingBoxSpacing(0.95F, 0.95F);
		this.thrustTimerSpeed = 1.0F / (this.random.nextFloat() + 1.0F) * 0.2F;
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
		return null;
	}

	@Override
	protected String getHurtSound() {
		return null;
	}

	@Override
	protected String getDeathSound() {
		return null;
	}

	@Override
	protected float getSoundVolume() {
		return 0.4F;
	}

	@Override
	protected int getDroppedItemId() {
		return 0;
	}

	@Override
	protected void dropItems() {
		int i = this.random.nextInt(3) + 1;

		for (int j = 0; j < i; j++) {
			this.dropItem(new ItemStack(Item.DYE, 1, 0), 0.0F);
		}
	}

	@Override
	public boolean interact(PlayerEntity player) {
		return false;
	}

	@Override
	public boolean isSubmergedInWater() {
		return this.world.updateMovementInFluid(this.boundingBox.expand(0.0, -0.6F, 0.0), Material.WATER, this);
	}

	@Override
	public void tickMovement() {
		super.tickMovement();
		this.lastTiltAngle = this.tiltAngle;
		this.lastRollAngle = this.rollAngle;
		this.lastThrustTimer = this.thrustTimer;
		this.lastTentacleAngle = this.tentacleAngle;
		this.thrustTimer = this.thrustTimer + this.thrustTimerSpeed;
		if (this.thrustTimer > (float) (Math.PI * 2)) {
			this.thrustTimer -= (float) (Math.PI * 2);
			if (this.random.nextInt(10) == 0) {
				this.thrustTimerSpeed = 1.0F / (this.random.nextFloat() + 1.0F) * 0.2F;
			}
		}

		if (this.isSubmergedInWater()) {
			if (this.thrustTimer < (float) Math.PI) {
				float f = this.thrustTimer / (float) Math.PI;
				this.tentacleAngle = MathHelper.sin(f * f * (float) Math.PI) * (float) Math.PI * 0.25F;
				if (f > 0.75) {
					this.swimVelocityScale = 1.0F;
					this.turningSpeed = 1.0F;
				} else {
					this.turningSpeed *= 0.8F;
				}
			} else {
				this.tentacleAngle = 0.0F;
				this.swimVelocityScale *= 0.9F;
				this.turningSpeed *= 0.99F;
			}

			if (!this.interpolateOnly) {
				this.velocityX = this.swimX * this.swimVelocityScale;
				this.velocityY = this.swimY * this.swimVelocityScale;
				this.velocityZ = this.swimZ * this.swimVelocityScale;
			}

			float g = MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
			this.bodyYaw = this.bodyYaw + (-((float)Math.atan2(this.velocityX, this.velocityZ)) * 180.0F / (float) Math.PI - this.bodyYaw) * 0.1F;
			this.yaw = this.bodyYaw;
			this.rollAngle = this.rollAngle + (float) Math.PI * this.turningSpeed * 1.5F;
			this.tiltAngle = this.tiltAngle + (-((float)Math.atan2(g, this.velocityY)) * 180.0F / (float) Math.PI - this.tiltAngle) * 0.1F;
		} else {
			this.tentacleAngle = MathHelper.abs(MathHelper.sin(this.thrustTimer)) * (float) Math.PI * 0.25F;
			if (!this.interpolateOnly) {
				this.velocityX = 0.0;
				this.velocityY -= 0.08;
				this.velocityY *= 0.98F;
				this.velocityZ = 0.0;
			}

			this.tiltAngle = (float)(this.tiltAngle + (-90.0F - this.tiltAngle) * 0.02);
		}
	}

	@Override
	public void travel(float x, float z) {
		this.move(this.velocityX, this.velocityY, this.velocityZ);
	}

	@Override
	protected void tickLiving() {
		if (this.random.nextInt(50) == 0 || !this.submergedInWater || this.swimX == 0.0F && this.swimY == 0.0F && this.swimZ == 0.0F) {
			float f = this.random.nextFloat() * (float) Math.PI * 2.0F;
			this.swimX = MathHelper.cos(f) * 0.2F;
			this.swimY = -0.1F + this.random.nextFloat() * 0.2F;
			this.swimZ = MathHelper.sin(f) * 0.2F;
		}

		this.tryDespawn();
	}
}
