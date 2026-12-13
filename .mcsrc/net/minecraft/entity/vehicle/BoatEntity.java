package net.minecraft.entity.vehicle;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class BoatEntity extends Entity {
	public int damageWobbleStrength = 0;
	public int damageWobbleTicks = 0;
	public int damageWobbleSide = 1;
	private int clientInterpolationSteps;
	private double clientX;
	private double clientY;
	private double clientZ;
	private double clientPitch;
	private double clientYaw;
	@Environment(EnvType.CLIENT)
	private double clientVelocityX;
	@Environment(EnvType.CLIENT)
	private double clientVelocityY;
	@Environment(EnvType.CLIENT)
	private double clientVelocityZ;

	public BoatEntity(World world) {
		super(world);
		this.blocksSameBlockSpawning = true;
		this.setBoundingBoxSpacing(1.5F, 0.6F);
		this.standingEyeHeight = this.height / 2.0F;
	}

	@Override
	protected boolean bypassesSteppingEffects() {
		return false;
	}

	@Override
	protected void initDataTracker() {
	}

	@Override
	public Box getCollisionAgainstShape(Entity other) {
		return other.boundingBox;
	}

	@Override
	public Box getBoundingBox() {
		return this.boundingBox;
	}

	@Override
	public boolean isPushable() {
		return true;
	}

	public BoatEntity(World world, double x, double y, double z) {
		this(world);
		this.setPosition(x, y + this.standingEyeHeight, z);
		this.velocityX = 0.0;
		this.velocityY = 0.0;
		this.velocityZ = 0.0;
		this.prevX = x;
		this.prevY = y;
		this.prevZ = z;
	}

	@Override
	public double getPassengerRidingHeight() {
		return this.height * 0.0 - 0.3F;
	}

	@Override
	public boolean damage(Entity damageSource, int amount) {
		if (!this.world.isRemote && !this.dead) {
			this.damageWobbleSide = -this.damageWobbleSide;
			this.damageWobbleTicks = 10;
			this.damageWobbleStrength += amount * 10;
			this.scheduleVelocityUpdate();
			if (this.damageWobbleStrength > 40) {
				if (this.passenger != null) {
					this.passenger.setVehicle(this);
				}

				for (int i = 0; i < 3; i++) {
					this.dropItem(Block.PLANKS.id, 1, 0.0F);
				}

				for (int var4 = 0; var4 < 2; var4++) {
					this.dropItem(Item.STICK.id, 1, 0.0F);
				}

				this.markDead();
			}

			return true;
		} else {
			return true;
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void animateHurt() {
		this.damageWobbleSide = -this.damageWobbleSide;
		this.damageWobbleTicks = 10;
		this.damageWobbleStrength = this.damageWobbleStrength + this.damageWobbleStrength * 10;
	}

	@Override
	public boolean isCollidable() {
		return !this.dead;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setPositionAndAnglesAvoidEntities(double x, double y, double z, float pitch, float yaw, int interpolationSteps) {
		this.clientX = x;
		this.clientY = y;
		this.clientZ = z;
		this.clientPitch = pitch;
		this.clientYaw = yaw;
		this.clientInterpolationSteps = interpolationSteps + 4;
		this.velocityX = this.clientVelocityX;
		this.velocityY = this.clientVelocityY;
		this.velocityZ = this.clientVelocityZ;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setVelocityClient(double x, double y, double z) {
		this.clientVelocityX = this.velocityX = x;
		this.clientVelocityY = this.velocityY = y;
		this.clientVelocityZ = this.velocityZ = z;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.damageWobbleTicks > 0) {
			this.damageWobbleTicks--;
		}

		if (this.damageWobbleStrength > 0) {
			this.damageWobbleStrength--;
		}

		this.prevX = this.x;
		this.prevY = this.y;
		this.prevZ = this.z;
		int i1 = 5;
		double d = 0.0;

		for (int j3 = 0; j3 < i1; j3++) {
			double i11 = this.boundingBox.minY + (this.boundingBox.maxY - this.boundingBox.minY) * (j3 + 0) / i1 - 0.125;
			double m15 = this.boundingBox.minY + (this.boundingBox.maxY - this.boundingBox.minY) * (j3 + 1) / i1 - 0.125;
			Box box = Box.createCached(this.boundingBox.minX, i11, this.boundingBox.minZ, this.boundingBox.maxX, m15, this.boundingBox.maxZ);
			if (this.world.isFluidInBox(box, Material.WATER)) {
				d += 1.0 / i1;
			}
		}

		if (this.world.isRemote) {
			if (this.clientInterpolationSteps > 0) {
				double e = this.x + (this.clientX - this.x) / this.clientInterpolationSteps;
				double j12 = this.y + (this.clientY - this.y) / this.clientInterpolationSteps;
				double n16 = this.z + (this.clientZ - this.z) / this.clientInterpolationSteps;
				double r22 = this.clientPitch - this.yaw;

				while (r22 < -180.0) {
					r22 += 360.0;
				}

				while (r22 >= 180.0) {
					r22 -= 360.0;
				}

				this.yaw = (float)(this.yaw + r22 / this.clientInterpolationSteps);
				this.pitch = (float)(this.pitch + (this.clientYaw - this.pitch) / this.clientInterpolationSteps);
				this.clientInterpolationSteps--;
				this.setPosition(e, j12, n16);
				this.setRotation(this.yaw, this.pitch);
			} else {
				double f = this.x + this.velocityX;
				double k13 = this.y + this.velocityY;
				double o17 = this.z + this.velocityZ;
				this.setPosition(f, k13, o17);
				if (this.onGround) {
					this.velocityX *= 0.5;
					this.velocityY *= 0.5;
					this.velocityZ *= 0.5;
				}

				this.velocityX *= 0.99F;
				this.velocityY *= 0.95F;
				this.velocityZ *= 0.99F;
			}
		} else {
			if (d < 1.0) {
				double g = d * 2.0 - 1.0;
				this.velocityY += 0.04F * g;
			} else {
				if (this.velocityY < 0.0) {
					this.velocityY /= 2.0;
				}

				this.velocityY += 0.007F;
			}

			if (this.passenger != null) {
				this.velocityX = this.velocityX + this.passenger.velocityX * 0.2;
				this.velocityZ = this.velocityZ + this.passenger.velocityZ * 0.2;
			}

			double h = 0.4;
			if (this.velocityX < -h) {
				this.velocityX = -h;
			}

			if (this.velocityX > h) {
				this.velocityX = h;
			}

			if (this.velocityZ < -h) {
				this.velocityZ = -h;
			}

			if (this.velocityZ > h) {
				this.velocityZ = h;
			}

			if (this.onGround) {
				this.velocityX *= 0.5;
				this.velocityY *= 0.5;
				this.velocityZ *= 0.5;
			}

			this.move(this.velocityX, this.velocityY, this.velocityZ);
			double l14 = Math.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
			if (l14 > 0.15) {
				double p18 = Math.cos(this.yaw * Math.PI / 180.0);
				double s23 = Math.sin(this.yaw * Math.PI / 180.0);

				for (int o25 = 0; o25 < 1.0 + l14 * 60.0; o25++) {
					double v = this.random.nextFloat() * 2.0F - 1.0F;
					double x = (this.random.nextInt(2) * 2 - 1) * 0.7;
					if (this.random.nextBoolean()) {
						double y = this.x - p18 * v * 0.8 + s23 * x;
						double a = this.z - s23 * v * 0.8 - p18 * x;
						this.world.addParticle("splash", y, this.y - 0.125, a, this.velocityX, this.velocityY, this.velocityZ);
					} else {
						double z = this.x + p18 + s23 * v * 0.7;
						double b = this.z + s23 - p18 * v * 0.7;
						this.world.addParticle("splash", z, this.y - 0.125, b, this.velocityX, this.velocityY, this.velocityZ);
					}
				}
			}

			if (!this.horizontalCollision || !(l14 > 0.15)) {
				this.velocityX *= 0.99F;
				this.velocityY *= 0.95F;
				this.velocityZ *= 0.99F;
			} else if (!this.world.isRemote) {
				this.markDead();

				for (int n19 = 0; n19 < 3; n19++) {
					this.dropItem(Block.PLANKS.id, 1, 0.0F);
				}

				for (int var28 = 0; var28 < 2; var28++) {
					this.dropItem(Item.STICK.id, 1, 0.0F);
				}
			}

			this.pitch = 0.0F;
			double q20 = this.yaw;
			double t24 = this.prevX - this.x;
			double u = this.prevZ - this.z;
			if (t24 * t24 + u * u > 0.001) {
				q20 = (float)(Math.atan2(u, t24) * 180.0 / Math.PI);
			}

			double w = q20 - this.yaw;

			while (w >= 180.0) {
				w -= 360.0;
			}

			while (w < -180.0) {
				w += 360.0;
			}

			if (w > 20.0) {
				w = 20.0;
			}

			if (w < -20.0) {
				w = -20.0;
			}

			this.yaw = (float)(this.yaw + w);
			this.setRotation(this.yaw, this.pitch);
			List list = this.world.getEntities(this, this.boundingBox.expand(0.2F, 0.0, 0.2F));
			if (list != null && list.size() > 0) {
				for (int p33 = 0; p33 < list.size(); p33++) {
					Entity entity = (Entity)list.get(p33);
					if (entity != this.passenger && entity.isPushable() && entity instanceof BoatEntity) {
						entity.onCollision(this);
					}
				}
			}

			for (int q34 = 0; q34 < 4; q34++) {
				int r36 = MathHelper.floor(this.x + (q34 % 2 - 0.5) * 0.8);
				int s39 = MathHelper.floor(this.y);
				int t40 = MathHelper.floor(this.z + (q34 / 2 - 0.5) * 0.8);
				if (this.world.getBlockId(r36, s39, t40) == Block.SNOW.id) {
					this.world.setBlock(r36, s39, t40, 0);
				}
			}

			if (this.passenger != null && this.passenger.dead) {
				this.passenger = null;
			}
		}
	}

	@Override
	public void updatePassengerPosition() {
		if (this.passenger != null) {
			double d = Math.cos(this.yaw * Math.PI / 180.0) * 0.4;
			double e = Math.sin(this.yaw * Math.PI / 180.0) * 0.4;
			this.passenger.setPosition(this.x + d, this.y + this.getPassengerRidingHeight() + this.passenger.getStandingEyeHeight(), this.z + e);
		}
	}

	@Override
	protected void writeNbt(NbtCompound nbt) {
	}

	@Override
	protected void readNbt(NbtCompound nbt) {
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getShadowRadius() {
		return 0.0F;
	}

	@Override
	public boolean interact(PlayerEntity player) {
		if (this.passenger != null && this.passenger instanceof PlayerEntity && this.passenger != player) {
			return true;
		}

		if (!this.world.isRemote) {
			player.setVehicle(this);
		}

		return true;
	}
}
