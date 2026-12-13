package net.minecraft.entity.projectile;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.stat.Stats;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class FishingBobberEntity extends Entity {
	private int blockX = -1;
	private int blockY = -1;
	private int blockZ = -1;
	private int blockId = 0;
	private boolean inGround = false;
	public int shake = 0;
	public PlayerEntity owner;
	private int removalTimer;
	private int inAirTime = 0;
	private int hookCountdown = 0;
	public Entity hookedEntity = null;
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

	public FishingBobberEntity(World world) {
		super(world);
		this.setBoundingBoxSpacing(0.25F, 0.25F);
		this.ignoreFrustumCull = true;
	}

	@Environment(EnvType.CLIENT)
	public FishingBobberEntity(World world, double x, double y, double z) {
		this(world);
		this.setPosition(x, y, z);
		this.ignoreFrustumCull = true;
	}

	public FishingBobberEntity(World world, PlayerEntity thrower) {
		super(world);
		this.ignoreFrustumCull = true;
		this.owner = thrower;
		this.owner.fishHook = this;
		this.setBoundingBoxSpacing(0.25F, 0.25F);
		this.setPositionAndAnglesKeepPrevAngles(thrower.x, thrower.y + 1.62 - thrower.standingEyeHeight, thrower.z, thrower.yaw, thrower.pitch);
		this.x = this.x - MathHelper.cos(this.yaw / 180.0F * (float) Math.PI) * 0.16F;
		this.y -= 0.1F;
		this.z = this.z - MathHelper.sin(this.yaw / 180.0F * (float) Math.PI) * 0.16F;
		this.setPosition(this.x, this.y, this.z);
		this.standingEyeHeight = 0.0F;
		float f = 0.4F;
		this.velocityX = -MathHelper.sin(this.yaw / 180.0F * (float) Math.PI) * MathHelper.cos(this.pitch / 180.0F * (float) Math.PI) * f;
		this.velocityZ = MathHelper.cos(this.yaw / 180.0F * (float) Math.PI) * MathHelper.cos(this.pitch / 180.0F * (float) Math.PI) * f;
		this.velocityY = -MathHelper.sin(this.pitch / 180.0F * (float) Math.PI) * f;
		this.setVelocity(this.velocityX, this.velocityY, this.velocityZ, 1.5F, 1.0F);
	}

	@Override
	protected void initDataTracker() {
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean shouldRender(double distance) {
		double d = this.boundingBox.getAverageSideLength() * 4.0;
		d *= 64.0;
		return distance < d * d;
	}

	public void setVelocity(double x, double y, double z, float speed, float divergence) {
		float f = MathHelper.sqrt(x * x + y * y + z * z);
		x /= f;
		y /= f;
		z /= f;
		x += this.random.nextGaussian() * 0.0075F * divergence;
		y += this.random.nextGaussian() * 0.0075F * divergence;
		z += this.random.nextGaussian() * 0.0075F * divergence;
		x *= speed;
		y *= speed;
		z *= speed;
		this.velocityX = x;
		this.velocityY = y;
		this.velocityZ = z;
		float g = MathHelper.sqrt(x * x + z * z);
		this.prevYaw = this.yaw = (float)(Math.atan2(x, z) * 180.0 / (float) Math.PI);
		this.prevPitch = this.pitch = (float)(Math.atan2(y, g) * 180.0 / (float) Math.PI);
		this.removalTimer = 0;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setPositionAndAnglesAvoidEntities(double x, double y, double z, float pitch, float yaw, int interpolationSteps) {
		this.clientX = x;
		this.clientY = y;
		this.clientZ = z;
		this.clientPitch = pitch;
		this.clientYaw = yaw;
		this.clientInterpolationSteps = interpolationSteps;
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
		if (this.clientInterpolationSteps > 0) {
			double d = this.x + (this.clientX - this.x) / this.clientInterpolationSteps;
			double e = this.y + (this.clientY - this.y) / this.clientInterpolationSteps;
			double f10 = this.z + (this.clientZ - this.z) / this.clientInterpolationSteps;
			double h13 = this.clientPitch - this.yaw;

			while (h13 < -180.0) {
				h13 += 360.0;
			}

			while (h13 >= 180.0) {
				h13 -= 360.0;
			}

			this.yaw = (float)(this.yaw + h13 / this.clientInterpolationSteps);
			this.pitch = (float)(this.pitch + (this.clientYaw - this.pitch) / this.clientInterpolationSteps);
			this.clientInterpolationSteps--;
			this.setPosition(d, e, f10);
			this.setRotation(this.yaw, this.pitch);
		} else {
			if (!this.world.isRemote) {
				ItemStack itemStack = this.owner.getHand();
				if (this.owner.dead
					|| !this.owner.isAlive()
					|| itemStack == null
					|| itemStack.getItem() != Item.FISHING_ROD
					|| this.getSquaredDistance(this.owner) > 1024.0) {
					this.markDead();
					this.owner.fishHook = null;
					return;
				}

				if (this.hookedEntity != null) {
					if (!this.hookedEntity.dead) {
						this.x = this.hookedEntity.x;
						this.y = this.hookedEntity.boundingBox.minY + this.hookedEntity.height * 0.8;
						this.z = this.hookedEntity.z;
						return;
					}

					this.hookedEntity = null;
				}
			}

			if (this.shake > 0) {
				this.shake--;
			}

			if (this.inGround) {
				int i3 = this.world.getBlockId(this.blockX, this.blockY, this.blockZ);
				if (i3 == this.blockId) {
					this.removalTimer++;
					if (this.removalTimer == 1200) {
						this.markDead();
					}

					return;
				}

				this.inGround = false;
				this.velocityX = this.velocityX * (this.random.nextFloat() * 0.2F);
				this.velocityY = this.velocityY * (this.random.nextFloat() * 0.2F);
				this.velocityZ = this.velocityZ * (this.random.nextFloat() * 0.2F);
				this.removalTimer = 0;
				this.inAirTime = 0;
			} else {
				this.inAirTime++;
			}

			Vec3d vec3d4 = Vec3d.createCached(this.x, this.y, this.z);
			Vec3d vec3d5 = Vec3d.createCached(this.x + this.velocityX, this.y + this.velocityY, this.z + this.velocityZ);
			HitResult hitResult7 = this.world.raycast(vec3d4, vec3d5);
			vec3d4 = Vec3d.createCached(this.x, this.y, this.z);
			vec3d5 = Vec3d.createCached(this.x + this.velocityX, this.y + this.velocityY, this.z + this.velocityZ);
			if (hitResult7 != null) {
				vec3d5 = Vec3d.createCached(hitResult7.pos.x, hitResult7.pos.y, hitResult7.pos.z);
			}

			Object object = null;
			List list = this.world.getEntities(this, this.boundingBox.stretch(this.velocityX, this.velocityY, this.velocityZ).expand(1.0, 1.0, 1.0));
			double g12 = 0.0;

			for (int j14 = 0; j14 < list.size(); j14++) {
				Entity entity16 = (Entity)list.get(j14);
				if (entity16.isCollidable() && (entity16 != this.owner || this.inAirTime >= 5)) {
					float h18 = 0.3F;
					Box box20 = entity16.boundingBox.expand(h18, h18, h18);
					HitResult hitResult22 = box20.raycast(vec3d4, vec3d5);
					if (hitResult22 != null) {
						double j23 = vec3d4.distanceTo(hitResult22.pos);
						if (j23 < g12 || g12 == 0.0) {
							object = entity16;
							g12 = j23;
						}
					}
				}
			}

			if (object != null) {
				hitResult7 = new HitResult((Entity)object);
			}

			if (hitResult7 != null) {
				if (hitResult7.entity != null) {
					if (hitResult7.entity.damage(this.owner, 0)) {
						this.hookedEntity = hitResult7.entity;
					}
				} else {
					this.inGround = true;
				}
			}

			if (!this.inGround) {
				this.move(this.velocityX, this.velocityY, this.velocityZ);
				float f15 = MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
				this.yaw = (float)(Math.atan2(this.velocityX, this.velocityZ) * 180.0 / (float) Math.PI);
				this.pitch = (float)(Math.atan2(this.velocityY, f15) * 180.0 / (float) Math.PI);

				while (this.pitch - this.prevPitch < -180.0F) {
					this.prevPitch -= 360.0F;
				}

				while (this.pitch - this.prevPitch >= 180.0F) {
					this.prevPitch += 360.0F;
				}

				while (this.yaw - this.prevYaw < -180.0F) {
					this.prevYaw -= 360.0F;
				}

				while (this.yaw - this.prevYaw >= 180.0F) {
					this.prevYaw += 360.0F;
				}

				this.pitch = this.prevPitch + (this.pitch - this.prevPitch) * 0.2F;
				this.yaw = this.prevYaw + (this.yaw - this.prevYaw) * 0.2F;
				float g17 = 0.92F;
				if (this.onGround || this.horizontalCollision) {
					g17 = 0.5F;
				}

				int k19 = 5;
				double i21 = 0.0;

				for (int l24 = 0; l24 < k19; l24++) {
					double l26 = this.boundingBox.minY + (this.boundingBox.maxY - this.boundingBox.minY) * (l24 + 0) / k19 - 0.125 + 0.125;
					double m29 = this.boundingBox.minY + (this.boundingBox.maxY - this.boundingBox.minY) * (l24 + 1) / k19 - 0.125 + 0.125;
					Box box34 = Box.createCached(this.boundingBox.minX, l26, this.boundingBox.minZ, this.boundingBox.maxX, m29, this.boundingBox.maxZ);
					if (this.world.isFluidInBox(box34, Material.WATER)) {
						i21 += 1.0 / k19;
					}
				}

				if (i21 > 0.0) {
					if (this.hookCountdown > 0) {
						this.hookCountdown--;
					} else {
						int var31 = 500;
						if (this.world.isRaining(MathHelper.floor(this.x), MathHelper.floor(this.y) + 1, MathHelper.floor(this.z))) {
							var31 = 300;
						}

						if (this.random.nextInt(var31) == 0) {
							this.hookCountdown = this.random.nextInt(30) + 10;
							this.velocityY -= 0.2F;
							this.world.playSound(this, "random.splash", 0.25F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
							float i27 = MathHelper.floor(this.boundingBox.minY);

							for (int m28 = 0; m28 < 1.0F + this.width * 20.0F; m28++) {
								float j30 = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
								float l32 = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
								this.world
									.addParticle("bubble", this.x + j30, i27 + 1.0F, this.z + l32, this.velocityX, this.velocityY - this.random.nextFloat() * 0.2F, this.velocityZ);
							}

							for (int var34 = 0; var34 < 1.0F + this.width * 20.0F; var34++) {
								float k31 = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
								float m33 = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
								this.world.addParticle("splash", this.x + k31, i27 + 1.0F, this.z + m33, this.velocityX, this.velocityY, this.velocityZ);
							}
						}
					}
				}

				if (this.hookCountdown > 0) {
					this.velocityY = this.velocityY - this.random.nextFloat() * this.random.nextFloat() * this.random.nextFloat() * 0.2;
				}

				double k25 = i21 * 2.0 - 1.0;
				this.velocityY += 0.04F * k25;
				if (i21 > 0.0) {
					g17 = (float)(g17 * 0.9);
					this.velocityY *= 0.8;
				}

				this.velocityX *= g17;
				this.velocityY *= g17;
				this.velocityZ *= g17;
				this.setPosition(this.x, this.y, this.z);
			}
		}
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		nbt.putShort("xTile", (short)this.blockX);
		nbt.putShort("yTile", (short)this.blockY);
		nbt.putShort("zTile", (short)this.blockZ);
		nbt.putByte("inTile", (byte)this.blockId);
		nbt.putByte("shake", (byte)this.shake);
		nbt.putByte("inGround", (byte)(this.inGround ? 1 : 0));
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		this.blockX = nbt.getShort("xTile");
		this.blockY = nbt.getShort("yTile");
		this.blockZ = nbt.getShort("zTile");
		this.blockId = nbt.getByte("inTile") & 255;
		this.shake = nbt.getByte("shake") & 255;
		this.inGround = nbt.getByte("inGround") == 1;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getShadowRadius() {
		return 0.0F;
	}

	public int use() {
		int i1 = 0;
		if (this.hookedEntity != null) {
			double d = this.owner.x - this.x;
			double f = this.owner.y - this.y;
			double h = this.owner.z - this.z;
			double j = MathHelper.sqrt(d * d + f * f + h * h);
			double l = 0.1;
			this.hookedEntity.velocityX += d * l;
			this.hookedEntity.velocityY = this.hookedEntity.velocityY + (f * l + MathHelper.sqrt(j) * 0.08);
			this.hookedEntity.velocityZ += h * l;
			i1 = 3;
		} else if (this.hookCountdown > 0) {
			ItemEntity itemEntity = new ItemEntity(this.world, this.x, this.y, this.z, new ItemStack(Item.RAW_FISH));
			double e = this.owner.x - this.x;
			double g = this.owner.y - this.y;
			double i8 = this.owner.z - this.z;
			double k = MathHelper.sqrt(e * e + g * g + i8 * i8);
			double m = 0.1;
			itemEntity.velocityX = e * m;
			itemEntity.velocityY = g * m + MathHelper.sqrt(k) * 0.08;
			itemEntity.velocityZ = i8 * m;
			this.world.spawnEntity(itemEntity);
			this.owner.increaseStat(Stats.FISH_CAUGHT, 1);
			i1 = 1;
		}

		if (this.inGround) {
			i1 = 2;
		}

		this.markDead();
		this.owner.fishHook = null;
		return i1;
	}
}
