package net.minecraft.entity.mob;

import net.minecraft.entity.Entity;
import net.minecraft.entity.FlyingEntity;
import net.minecraft.entity.Monster;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.item.Item;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class GhastEntity extends FlyingEntity implements Monster {
	public int floatDuration = 0;
	public double targetX;
	public double targetY;
	public double targetZ;
	private Entity target = null;
	private int angerCooldown = 0;
	public int lastChargeTime = 0;
	public int chargeTime = 0;

	public GhastEntity(World world) {
		super(world);
		this.texture = "/mob/ghast.png";
		this.setBoundingBoxSpacing(4.0F, 4.0F);
		this.fireImmune = true;
	}

	@Override
	protected void initDataTracker() {
		super.initDataTracker();
		this.dataTracker.startTracking(16, (byte)0);
	}

	@Override
	public void tick() {
		super.tick();
		int i = this.dataTracker.getByte(16);
		this.texture = i == 1 ? "/mob/ghast_fire.png" : "/mob/ghast.png";
	}

	@Override
	protected void tickLiving() {
		if (!this.world.isRemote && this.world.difficulty == 0) {
			this.markDead();
		}

		this.tryDespawn();
		this.lastChargeTime = this.chargeTime;
		double d = this.targetX - this.x;
		double e = this.targetY - this.y;
		double f = this.targetZ - this.z;
		double g = MathHelper.sqrt(d * d + e * e + f * f);
		if (g < 1.0 || g > 60.0) {
			this.targetX = this.x + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
			this.targetY = this.y + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
			this.targetZ = this.z + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
		}

		if (this.floatDuration-- <= 0) {
			this.floatDuration = this.floatDuration + this.random.nextInt(5) + 2;
			if (this.canReach(this.targetX, this.targetY, this.targetZ, g)) {
				this.velocityX += d / g * 0.1;
				this.velocityY += e / g * 0.1;
				this.velocityZ += f / g * 0.1;
			} else {
				this.targetX = this.x;
				this.targetY = this.y;
				this.targetZ = this.z;
			}
		}

		if (this.target != null && this.target.dead) {
			this.target = null;
		}

		if (this.target == null || this.angerCooldown-- <= 0) {
			this.target = this.world.getClosestPlayer(this, 100.0);
			if (this.target != null) {
				this.angerCooldown = 20;
			}
		}

		double h = 64.0;
		if (this.target != null && this.target.getSquaredDistance(this) < h * h) {
			double i6 = this.target.x - this.x;
			double j9 = this.target.boundingBox.minY + this.target.height / 2.0F - (this.y + this.height / 2.0F);
			double k = this.target.z - this.z;
			this.bodyYaw = this.yaw = -((float)Math.atan2(i6, k)) * 180.0F / (float) Math.PI;
			if (this.canSee(this.target)) {
				if (this.chargeTime == 10) {
					this.world.playSound(this, "mob.ghast.charge", this.getSoundVolume(), (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
				}

				this.chargeTime++;
				if (this.chargeTime == 20) {
					this.world.playSound(this, "mob.ghast.fireball", this.getSoundVolume(), (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
					FireballEntity fireballEntity = new FireballEntity(this.world, this, i6, j9, k);
					double l = 4.0;
					Vec3d vec3d = this.getLookVector(1.0F);
					fireballEntity.x = this.x + vec3d.x * l;
					fireballEntity.y = this.y + this.height / 2.0F + 0.5;
					fireballEntity.z = this.z + vec3d.z * l;
					this.world.spawnEntity(fireballEntity);
					this.chargeTime = -40;
				}
			} else if (this.chargeTime > 0) {
				this.chargeTime--;
			}
		} else {
			this.bodyYaw = this.yaw = -((float)Math.atan2(this.velocityX, this.velocityZ)) * 180.0F / (float) Math.PI;
			if (this.chargeTime > 0) {
				this.chargeTime--;
			}
		}

		if (!this.world.isRemote) {
			int i7 = this.dataTracker.getByte(16);
			int j8 = (byte)(this.chargeTime > 10 ? 1 : 0);
			if (i7 != j8) {
				this.dataTracker.set(16, Byte.valueOf((byte)j8));
			}
		}
	}

	private boolean canReach(double x, double y, double z, double steps) {
		double d = (this.targetX - this.x) / steps;
		double e = (this.targetY - this.y) / steps;
		double f = (this.targetZ - this.z) / steps;
		Box box = this.boundingBox.copy();

		for (int i = 1; i < steps; i++) {
			box.translate(d, e, f);
			if (this.world.getEntityCollisions(this, box).size() > 0) {
				return false;
			}
		}

		return true;
	}

	@Override
	protected String getRandomSound() {
		return "mob.ghast.moan";
	}

	@Override
	protected String getHurtSound() {
		return "mob.ghast.scream";
	}

	@Override
	protected String getDeathSound() {
		return "mob.ghast.death";
	}

	@Override
	protected int getDroppedItemId() {
		return Item.GUNPOWDER.id;
	}

	@Override
	protected float getSoundVolume() {
		return 10.0F;
	}

	@Override
	public boolean canSpawn() {
		return this.random.nextInt(20) == 0 && super.canSpawn() && this.world.difficulty > 0;
	}

	@Override
	public int getLimitPerChunk() {
		return 1;
	}
}
