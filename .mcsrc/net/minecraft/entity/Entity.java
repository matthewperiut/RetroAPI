package net.minecraft.entity;

import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.LiquidBlock;
import net.minecraft.block.material.Material;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtList;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public abstract class Entity {
	private static int nextId = 0;
	public int id = nextId++;
	public double renderDistanceMultiplier = 1.0;
	public boolean blocksSameBlockSpawning = false;
	public Entity passenger;
	public Entity vehicle;
	public World world;
	public double prevX;
	public double prevY;
	public double prevZ;
	public double x;
	public double y;
	public double z;
	public double velocityX;
	public double velocityY;
	public double velocityZ;
	public float yaw;
	public float pitch;
	public float prevYaw;
	public float prevPitch;
	public final Box boundingBox = Box.create(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
	public boolean onGround = false;
	public boolean horizontalCollision;
	public boolean verticalCollision;
	public boolean hasCollided = false;
	public boolean velocityModified = false;
	public boolean slowed;
	public boolean keepVelocityOnCollision = true;
	public boolean dead = false;
	public float standingEyeHeight = 0.0F;
	public float width = 0.6F;
	public float height = 1.8F;
	public float prevHorizontalSpeed = 0.0F;
	public float horizontalSpeed = 0.0F;
	protected float fallDistance = 0.0F;
	private int nextStepSoundDistance = 1;
	public double lastTickX;
	public double lastTickY;
	public double lastTickZ;
	public float cameraOffset = 0.0F;
	public float stepHeight = 0.0F;
	public boolean noClip = false;
	public float pushSpeedReduction = 0.0F;
	protected Random random = new Random();
	public int age = 0;
	public int fireImmunityTicks = 1;
	public int fireTicks = 0;
	protected int maxAir = 300;
	protected boolean submergedInWater = false;
	public int hearts = 0;
	public int air = 300;
	private boolean firstTick = true;
	@Environment(EnvType.CLIENT)
	public String skinUrl;
	@Environment(EnvType.CLIENT)
	public String capeUrl;
	protected boolean fireImmune = false;
	protected DataTracker dataTracker = new DataTracker();
	public float minBrightness = 0.0F;
	private double vehiclePitchDelta;
	private double vehicleYawDelta;
	public boolean isPersistent = false;
	public int chunkX;
	public int chunkSlice;
	public int chunkZ;
	@Environment(EnvType.CLIENT)
	public int trackedPosX;
	@Environment(EnvType.CLIENT)
	public int trackedPosY;
	@Environment(EnvType.CLIENT)
	public int trackedPosZ;
	public boolean ignoreFrustumCull;

	public Entity(World world) {
		this.world = world;
		this.setPosition(0.0, 0.0, 0.0);
		this.dataTracker.startTracking(0, (byte)0);
		this.initDataTracker();
	}

	protected abstract void initDataTracker();

	public DataTracker getDataTracker() {
		return this.dataTracker;
	}

	@Override
	public boolean equals(Object object) {
		return object instanceof Entity ? ((Entity)object).id == this.id : false;
	}

	@Override
	public int hashCode() {
		return this.id;
	}

	@Environment(EnvType.CLIENT)
	protected void teleportTop() {
		if (this.world != null) {
			while (this.y > 0.0) {
				this.setPosition(this.x, this.y, this.z);
				if (this.world.getEntityCollisions(this, this.boundingBox).size() == 0) {
					break;
				}

				this.y++;
			}

			this.velocityX = this.velocityY = this.velocityZ = 0.0;
			this.pitch = 0.0F;
		}
	}

	public void markDead() {
		this.dead = true;
	}

	protected void setBoundingBoxSpacing(float spacingXZ, float spacingY) {
		this.width = spacingXZ;
		this.height = spacingY;
	}

	protected void setRotation(float yaw, float pitch) {
		this.yaw = yaw % 360.0F;
		this.pitch = pitch % 360.0F;
	}

	public void setPosition(double x, double y, double z) {
		this.x = x;
		this.y = y;
		this.z = z;
		float f = this.width / 2.0F;
		float g = this.height;
		this.boundingBox.set(x - f, y - this.standingEyeHeight + this.cameraOffset, z - f, x + f, y - this.standingEyeHeight + this.cameraOffset + g, z + f);
	}

	@Environment(EnvType.CLIENT)
	public void changeLookDirection(float cursorDeltaX, float cursorDeltaY) {
		float f = this.pitch;
		float g = this.yaw;
		this.yaw = (float)(this.yaw + cursorDeltaX * 0.15);
		this.pitch = (float)(this.pitch - cursorDeltaY * 0.15);
		if (this.pitch < -90.0F) {
			this.pitch = -90.0F;
		}

		if (this.pitch > 90.0F) {
			this.pitch = 90.0F;
		}

		this.prevPitch = this.prevPitch + (this.pitch - f);
		this.prevYaw = this.prevYaw + (this.yaw - g);
	}

	public void tick() {
		this.baseTick();
	}

	public void baseTick() {
		if (this.vehicle != null && this.vehicle.dead) {
			this.vehicle = null;
		}

		this.age++;
		this.prevHorizontalSpeed = this.horizontalSpeed;
		this.prevX = this.x;
		this.prevY = this.y;
		this.prevZ = this.z;
		this.prevPitch = this.pitch;
		this.prevYaw = this.yaw;
		if (this.checkWaterCollisions()) {
			if (!this.submergedInWater && !this.firstTick) {
				float f = MathHelper.sqrt(this.velocityX * this.velocityX * 0.2F + this.velocityY * this.velocityY + this.velocityZ * this.velocityZ * 0.2F) * 0.2F;
				if (f > 1.0F) {
					f = 1.0F;
				}

				this.world.playSound(this, "random.splash", f, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
				float g = MathHelper.floor(this.boundingBox.minY);

				for (int i3 = 0; i3 < 1.0F + this.width * 20.0F; i3++) {
					float h = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
					float j = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
					this.world.addParticle("bubble", this.x + h, g + 1.0F, this.z + j, this.velocityX, this.velocityY - this.random.nextFloat() * 0.2F, this.velocityZ);
				}

				for (int var6 = 0; var6 < 1.0F + this.width * 20.0F; var6++) {
					float i5 = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
					float k = (this.random.nextFloat() * 2.0F - 1.0F) * this.width;
					this.world.addParticle("splash", this.x + i5, g + 1.0F, this.z + k, this.velocityX, this.velocityY, this.velocityZ);
				}
			}

			this.fallDistance = 0.0F;
			this.submergedInWater = true;
			this.fireTicks = 0;
		} else {
			this.submergedInWater = false;
		}

		if (this.world.isRemote) {
			this.fireTicks = 0;
		} else if (this.fireTicks > 0) {
			if (this.fireImmune) {
				this.fireTicks -= 4;
				if (this.fireTicks < 0) {
					this.fireTicks = 0;
				}
			} else {
				if (this.fireTicks % 20 == 0) {
					this.damage(null, 1);
				}

				this.fireTicks--;
			}
		}

		if (this.isTouchingLava()) {
			this.setOnFire();
		}

		if (this.y < -64.0) {
			this.tickInVoid();
		}

		if (!this.world.isRemote) {
			this.setFlag(0, this.fireTicks > 0);
			this.setFlag(2, this.vehicle != null);
		}

		this.firstTick = false;
	}

	protected void setOnFire() {
		if (!this.fireImmune) {
			this.damage(null, 4);
			this.fireTicks = 600;
		}
	}

	protected void tickInVoid() {
		this.markDead();
	}

	public boolean getEntitiesInside(double offsetX, double offsetY, double offsetZ) {
		Box box = this.boundingBox.offset(offsetX, offsetY, offsetZ);
		List list = this.world.getEntityCollisions(this, box);
		return list.size() > 0 ? false : !this.world.isBoxSubmergedInFluid(box);
	}

	public void move(double dx, double dy, double dz) {
		if (this.noClip) {
			this.boundingBox.translate(dx, dy, dz);
			this.x = (this.boundingBox.minX + this.boundingBox.maxX) / 2.0;
			this.y = this.boundingBox.minY + this.standingEyeHeight - this.cameraOffset;
			this.z = (this.boundingBox.minZ + this.boundingBox.maxZ) / 2.0;
		} else {
			this.cameraOffset *= 0.4F;
			double d = this.x;
			double e = this.z;
			if (this.slowed) {
				this.slowed = false;
				dx *= 0.25;
				dy *= 0.05F;
				dz *= 0.25;
				this.velocityX = 0.0;
				this.velocityY = 0.0;
				this.velocityZ = 0.0;
			}

			double f = dx;
			double g = dy;
			double h = dz;
			Box box9 = this.boundingBox.copy();
			int i10 = this.onGround && this.isSneaking() ? 1 : 0;
			if (i10 != 0) {
				double i11 = 0.05;

				while (dx != 0.0 && this.world.getEntityCollisions(this, this.boundingBox.offset(dx, -1.0, 0.0)).size() == 0) {
					if (dx < i11 && dx >= -i11) {
						dx = 0.0;
					} else if (dx > 0.0) {
						dx -= i11;
					} else {
						dx += i11;
					}

					f = dx;
				}

				for (; dz != 0.0 && this.world.getEntityCollisions(this, this.boundingBox.offset(0.0, -1.0, dz)).size() == 0; h = dz) {
					if (dz < i11 && dz >= -i11) {
						dz = 0.0;
					} else if (dz > 0.0) {
						dz -= i11;
					} else {
						dz += i11;
					}
				}
			}

			List list = this.world.getEntityCollisions(this, this.boundingBox.stretch(dx, dy, dz));

			for (int j13 = 0; j13 < list.size(); j13++) {
				dy = ((Box)list.get(j13)).getYOffset(this.boundingBox, dy);
			}

			this.boundingBox.translate(0.0, dy, 0.0);
			if (!this.keepVelocityOnCollision && g != dy) {
				dz = 0.0;
				dy = 0.0;
				dx = 0.0;
			}

			int var38 = this.onGround || g != dy && g < 0.0;

			for (int k14 = 0; k14 < list.size(); k14++) {
				dx = ((Box)list.get(k14)).getXOffset(this.boundingBox, dx);
			}

			this.boundingBox.translate(dx, 0.0, 0.0);
			if (!this.keepVelocityOnCollision && f != dx) {
				dz = 0.0;
				dy = 0.0;
				dx = 0.0;
			}

			for (int var39 = 0; var39 < list.size(); var39++) {
				dz = ((Box)list.get(var39)).getZOffset(this.boundingBox, dz);
			}

			this.boundingBox.translate(0.0, 0.0, dz);
			if (!this.keepVelocityOnCollision && h != dz) {
				dz = 0.0;
				dy = 0.0;
				dx = 0.0;
			}

			if (this.stepHeight > 0.0F && var38 && (i10 != 0 || this.cameraOffset < 0.05F) && (f != dx || h != dz)) {
				double j15 = dx;
				double l17 = dy;
				double n19 = dz;
				dx = f;
				dy = this.stepHeight;
				dz = h;
				Box box24 = this.boundingBox.copy();
				this.boundingBox.clone(box9);
				list = this.world.getEntityCollisions(this, this.boundingBox.stretch(dx, dy, dz));

				for (int r = 0; r < list.size(); r++) {
					dy = ((Box)list.get(r)).getYOffset(this.boundingBox, dy);
				}

				this.boundingBox.translate(0.0, dy, 0.0);
				if (!this.keepVelocityOnCollision && g != dy) {
					dz = 0.0;
					dy = 0.0;
					dx = 0.0;
				}

				for (int var48 = 0; var48 < list.size(); var48++) {
					dx = ((Box)list.get(var48)).getXOffset(this.boundingBox, dx);
				}

				this.boundingBox.translate(dx, 0.0, 0.0);
				if (!this.keepVelocityOnCollision && f != dx) {
					dz = 0.0;
					dy = 0.0;
					dx = 0.0;
				}

				for (int var49 = 0; var49 < list.size(); var49++) {
					dz = ((Box)list.get(var49)).getZOffset(this.boundingBox, dz);
				}

				this.boundingBox.translate(0.0, 0.0, dz);
				if (!this.keepVelocityOnCollision && h != dz) {
					dz = 0.0;
					dy = 0.0;
					dx = 0.0;
				}

				if (!this.keepVelocityOnCollision && g != dy) {
					dz = 0.0;
					dy = 0.0;
					dx = 0.0;
				} else {
					dy = -this.stepHeight;

					for (int var50 = 0; var50 < list.size(); var50++) {
						dy = ((Box)list.get(var50)).getYOffset(this.boundingBox, dy);
					}

					this.boundingBox.translate(0.0, dy, 0.0);
				}

				if (j15 * j15 + n19 * n19 >= dx * dx + dz * dz) {
					dx = j15;
					dy = l17;
					dz = n19;
					this.boundingBox.clone(box24);
				} else {
					double o28 = this.boundingBox.minY - (int)this.boundingBox.minY;
					if (o28 > 0.0) {
						this.cameraOffset = (float)(this.cameraOffset + (o28 + 0.01));
					}
				}
			}

			this.x = (this.boundingBox.minX + this.boundingBox.maxX) / 2.0;
			this.y = this.boundingBox.minY + this.standingEyeHeight - this.cameraOffset;
			this.z = (this.boundingBox.minZ + this.boundingBox.maxZ) / 2.0;
			this.horizontalCollision = f != dx || h != dz;
			this.verticalCollision = g != dy;
			this.onGround = g != dy && g < 0.0;
			this.hasCollided = this.horizontalCollision || this.verticalCollision;
			this.fall(dy, this.onGround);
			if (f != dx) {
				this.velocityX = 0.0;
			}

			if (g != dy) {
				this.velocityY = 0.0;
			}

			if (h != dz) {
				this.velocityZ = 0.0;
			}

			double k16 = this.x - d;
			double m18 = this.z - e;
			if (this.bypassesSteppingEffects() && i10 == 0 && this.vehicle == null) {
				this.horizontalSpeed = (float)(this.horizontalSpeed + MathHelper.sqrt(k16 * k16 + m18 * m18) * 0.6);
				int l20 = MathHelper.floor(this.x);
				int n22 = MathHelper.floor(this.y - 0.2F - this.standingEyeHeight);
				int p = MathHelper.floor(this.z);
				int s = this.world.getBlockId(l20, n22, p);
				if (this.world.getBlockId(l20, n22 - 1, p) == Block.FENCE.id) {
					s = this.world.getBlockId(l20, n22 - 1, p);
				}

				if (this.horizontalSpeed > this.nextStepSoundDistance && s > 0) {
					this.nextStepSoundDistance++;
					BlockSoundGroup blockSoundGroup = Block.BLOCKS[s].soundGroup;
					if (this.world.getBlockId(l20, n22 + 1, p) == Block.SNOW.id) {
						blockSoundGroup = Block.SNOW.soundGroup;
						this.world.playSound(this, blockSoundGroup.getSound(), blockSoundGroup.getVolume() * 0.15F, blockSoundGroup.getPitch());
					} else if (!Block.BLOCKS[s].material.isFluid()) {
						this.world.playSound(this, blockSoundGroup.getSound(), blockSoundGroup.getVolume() * 0.15F, blockSoundGroup.getPitch());
					}

					Block.BLOCKS[s].onSteppedOn(this.world, l20, n22, p, this);
				}
			}

			int m21 = MathHelper.floor(this.boundingBox.minX + 0.001);
			int o23 = MathHelper.floor(this.boundingBox.minY + 0.001);
			int q = MathHelper.floor(this.boundingBox.minZ + 0.001);
			int t = MathHelper.floor(this.boundingBox.maxX - 0.001);
			int u = MathHelper.floor(this.boundingBox.maxY - 0.001);
			int v = MathHelper.floor(this.boundingBox.maxZ - 0.001);
			if (this.world.isRegionLoaded(m21, o23, q, t, u, v)) {
				for (int w = m21; w <= t; w++) {
					for (int y = o23; y <= u; y++) {
						for (int z = q; z <= v; z++) {
							int a = this.world.getBlockId(w, y, z);
							if (a > 0) {
								Block.BLOCKS[a].onEntityCollision(this.world, w, y, z, this);
							}
						}
					}
				}
			}

			int x = this.isWet();
			if (this.world.isFireOrLavaInBox(this.boundingBox.contract(0.001, 0.001, 0.001))) {
				this.damage(1);
				if (x == 0) {
					this.fireTicks++;
					if (this.fireTicks == 0) {
						this.fireTicks = 300;
					}
				}
			} else if (this.fireTicks <= 0) {
				this.fireTicks = -this.fireImmunityTicks;
			}

			if (x != 0 && this.fireTicks > 0) {
				this.world.playSound(this, "random.fizz", 0.7F, 1.6F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
				this.fireTicks = -this.fireImmunityTicks;
			}
		}
	}

	protected boolean bypassesSteppingEffects() {
		return true;
	}

	protected void fall(double heightDifference, boolean onGround) {
		if (onGround) {
			if (this.fallDistance > 0.0F) {
				this.onLanding(this.fallDistance);
				this.fallDistance = 0.0F;
			}
		} else if (heightDifference < 0.0) {
			this.fallDistance = (float)(this.fallDistance - heightDifference);
		}
	}

	public Box getBoundingBox() {
		return null;
	}

	protected void damage(int amount) {
		if (!this.fireImmune) {
			this.damage(null, amount);
		}
	}

	protected void onLanding(float fallDistance) {
		if (this.passenger != null) {
			this.passenger.onLanding(fallDistance);
		}
	}

	public boolean isWet() {
		return this.submergedInWater || this.world.isRaining(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z));
	}

	public boolean isSubmergedInWater() {
		return this.submergedInWater;
	}

	public boolean checkWaterCollisions() {
		return this.world.updateMovementInFluid(this.boundingBox.expand(0.0, -0.4F, 0.0).contract(0.001, 0.001, 0.001), Material.WATER, this);
	}

	public boolean isInFluid(Material material) {
		double d = this.y + this.getEyeHeight();
		int i = MathHelper.floor(this.x);
		int j = MathHelper.floor(MathHelper.floor(d));
		int k = MathHelper.floor(this.z);
		int l = this.world.getBlockId(i, j, k);
		if (l != 0 && Block.BLOCKS[l].material == material) {
			float f = LiquidBlock.getFluidHeightFromMeta(this.world.getBlockMeta(i, j, k)) - 0.11111111F;
			float g = j + 1 - f;
			return d < g;
		} else {
			return false;
		}
	}

	public float getEyeHeight() {
		return 0.0F;
	}

	public boolean isTouchingLava() {
		return this.world.isMaterialInBox(this.boundingBox.expand(-0.1F, -0.4F, -0.1F), Material.LAVA);
	}

	public void moveNonSolid(float f, float g, float h) {
		float f4 = MathHelper.sqrt(f * f + g * g);
		if (!(f4 < 0.01F)) {
			if (f4 < 1.0F) {
				f4 = 1.0F;
			}

			f4 = h / f4;
			f *= f4;
			g *= f4;
			float g5 = MathHelper.sin(this.yaw * (float) Math.PI / 180.0F);
			float h6 = MathHelper.cos(this.yaw * (float) Math.PI / 180.0F);
			this.velocityX += f * h6 - g * g5;
			this.velocityZ += g * h6 + f * g5;
		}
	}

	public float getBrightnessAtEyes(float tickDelta) {
		int i = MathHelper.floor(this.x);
		double d = (this.boundingBox.maxY - this.boundingBox.minY) * 0.66;
		int j = MathHelper.floor(this.y - this.standingEyeHeight + d);
		int k = MathHelper.floor(this.z);
		if (this.world
			.isRegionLoaded(
				MathHelper.floor(this.boundingBox.minX),
				MathHelper.floor(this.boundingBox.minY),
				MathHelper.floor(this.boundingBox.minZ),
				MathHelper.floor(this.boundingBox.maxX),
				MathHelper.floor(this.boundingBox.maxY),
				MathHelper.floor(this.boundingBox.maxZ)
			)) {
			float f = this.world.getLuminance(i, j, k);
			if (f < this.minBrightness) {
				f = this.minBrightness;
			}

			return f;
		} else {
			return this.minBrightness;
		}
	}

	public void setWorld(World world) {
		this.world = world;
	}

	public void setPositionAndAngles(double x, double y, double z, float yaw, float pitch) {
		this.prevX = this.x = x;
		this.prevY = this.y = y;
		this.prevZ = this.z = z;
		this.prevYaw = this.yaw = yaw;
		this.prevPitch = this.pitch = pitch;
		this.cameraOffset = 0.0F;
		double d = this.prevYaw - yaw;
		if (d < -180.0) {
			this.prevYaw += 360.0F;
		}

		if (d >= 180.0) {
			this.prevYaw -= 360.0F;
		}

		this.setPosition(this.x, this.y, this.z);
		this.setRotation(yaw, pitch);
	}

	public void setPositionAndAnglesKeepPrevAngles(double x, double y, double z, float yaw, float pitch) {
		this.lastTickX = this.prevX = this.x = x;
		this.lastTickY = this.prevY = this.y = y + this.standingEyeHeight;
		this.lastTickZ = this.prevZ = this.z = z;
		this.yaw = yaw;
		this.pitch = pitch;
		this.setPosition(this.x, this.y, this.z);
	}

	public float getDistance(Entity entity) {
		float f = (float)(this.x - entity.x);
		float g = (float)(this.y - entity.y);
		float h = (float)(this.z - entity.z);
		return MathHelper.sqrt(f * f + g * g + h * h);
	}

	public double getSquaredDistance(double x, double y, double z) {
		double d = this.x - x;
		double e = this.y - y;
		double f = this.z - z;
		return d * d + e * e + f * f;
	}

	public double getDistance(double x, double y, double z) {
		double d = this.x - x;
		double e = this.y - y;
		double f = this.z - z;
		return MathHelper.sqrt(d * d + e * e + f * f);
	}

	public double getSquaredDistance(Entity entity) {
		double d = this.x - entity.x;
		double e = this.y - entity.y;
		double f = this.z - entity.z;
		return d * d + e * e + f * f;
	}

	public void onPlayerInteraction(PlayerEntity player) {
	}

	public void onCollision(Entity otherEntity) {
		if (otherEntity.passenger != this && otherEntity.vehicle != this) {
			double d = otherEntity.x - this.x;
			double e = otherEntity.z - this.z;
			double f = MathHelper.absMax(d, e);
			if (f >= 0.01F) {
				f = MathHelper.sqrt(f);
				d /= f;
				e /= f;
				double g = 1.0 / f;
				if (g > 1.0) {
					g = 1.0;
				}

				d *= g;
				e *= g;
				d *= 0.05F;
				e *= 0.05F;
				d *= 1.0F - this.pushSpeedReduction;
				e *= 1.0F - this.pushSpeedReduction;
				this.addVelocity(-d, 0.0, -e);
				otherEntity.addVelocity(d, 0.0, e);
			}
		}
	}

	public void addVelocity(double x, double y, double z) {
		this.velocityX += x;
		this.velocityY += y;
		this.velocityZ += z;
	}

	protected void scheduleVelocityUpdate() {
		this.velocityModified = true;
	}

	public boolean damage(Entity damageSource, int amount) {
		this.scheduleVelocityUpdate();
		return false;
	}

	public boolean isCollidable() {
		return false;
	}

	public boolean isPushable() {
		return false;
	}

	public void updateKilledAchievement(Entity entityKilled, int score) {
	}

	@Environment(EnvType.CLIENT)
	public boolean shouldRender(Vec3d pos) {
		double d = this.x - pos.x;
		double e = this.y - pos.y;
		double f = this.z - pos.z;
		double g = d * d + e * e + f * f;
		return this.shouldRender(g);
	}

	@Environment(EnvType.CLIENT)
	public boolean shouldRender(double distance) {
		double d = this.boundingBox.getAverageSideLength();
		d *= 64.0 * this.renderDistanceMultiplier;
		return distance < d * d;
	}

	@Environment(EnvType.CLIENT)
	public String getTexture() {
		return null;
	}

	public boolean saveSelfNbt(NbtCompound nbt) {
		String string = this.getRegistryEntry();
		if (!this.dead && string != null) {
			nbt.putString("id", string);
			this.write(nbt);
			return true;
		} else {
			return false;
		}
	}

	public void write(NbtCompound nbt) {
		nbt.put("Pos", this.toNbtList(this.x, this.y + this.cameraOffset, this.z));
		nbt.put("Motion", this.toNbtList(this.velocityX, this.velocityY, this.velocityZ));
		nbt.put("Rotation", this.toNbtList(this.yaw, this.pitch));
		nbt.putFloat("FallDistance", this.fallDistance);
		nbt.putShort("Fire", (short)this.fireTicks);
		nbt.putShort("Air", (short)this.air);
		nbt.putBoolean("OnGround", this.onGround);
		this.writeNbt(nbt);
	}

	public void read(NbtCompound nbt) {
		NbtList nbtList2 = nbt.getList("Pos");
		NbtList nbtList3 = nbt.getList("Motion");
		NbtList nbtList4 = nbt.getList("Rotation");
		this.velocityX = ((NbtDouble)nbtList3.get(0)).value;
		this.velocityY = ((NbtDouble)nbtList3.get(1)).value;
		this.velocityZ = ((NbtDouble)nbtList3.get(2)).value;
		if (Math.abs(this.velocityX) > 10.0) {
			this.velocityX = 0.0;
		}

		if (Math.abs(this.velocityY) > 10.0) {
			this.velocityY = 0.0;
		}

		if (Math.abs(this.velocityZ) > 10.0) {
			this.velocityZ = 0.0;
		}

		this.prevX = this.lastTickX = this.x = ((NbtDouble)nbtList2.get(0)).value;
		this.prevY = this.lastTickY = this.y = ((NbtDouble)nbtList2.get(1)).value;
		this.prevZ = this.lastTickZ = this.z = ((NbtDouble)nbtList2.get(2)).value;
		this.prevYaw = this.yaw = ((NbtFloat)nbtList4.get(0)).value;
		this.prevPitch = this.pitch = ((NbtFloat)nbtList4.get(1)).value;
		this.fallDistance = nbt.getFloat("FallDistance");
		this.fireTicks = nbt.getShort("Fire");
		this.air = nbt.getShort("Air");
		this.onGround = nbt.getBoolean("OnGround");
		this.setPosition(this.x, this.y, this.z);
		this.setRotation(this.yaw, this.pitch);
		this.readNbt(nbt);
	}

	public final String getRegistryEntry() {
		return EntityRegistry.getId(this);
	}

	protected abstract void readNbt(NbtCompound nbt);

	protected abstract void writeNbt(NbtCompound nbt);

	protected NbtList toNbtList(double... values) {
		NbtList nbtList = new NbtList();

		for (double d : values) {
			nbtList.add(new NbtDouble(d));
		}

		return nbtList;
	}

	protected NbtList toNbtList(float... values) {
		NbtList nbtList = new NbtList();

		for (float f : values) {
			nbtList.add(new NbtFloat(f));
		}

		return nbtList;
	}

	@Environment(EnvType.CLIENT)
	public float getShadowRadius() {
		return this.height / 2.0F;
	}

	public ItemEntity dropItem(int id, int amount) {
		return this.dropItem(id, amount, 0.0F);
	}

	public ItemEntity dropItem(int id, int amount, float yOffset) {
		return this.dropItem(new ItemStack(id, amount, 0), yOffset);
	}

	public ItemEntity dropItem(ItemStack itemStack, float yOffset) {
		ItemEntity itemEntity = new ItemEntity(this.world, this.x, this.y + yOffset, this.z, itemStack);
		itemEntity.pickupDelay = 10;
		this.world.spawnEntity(itemEntity);
		return itemEntity;
	}

	public boolean isAlive() {
		return !this.dead;
	}

	public boolean isInsideWall() {
		for (int i = 0; i < 8; i++) {
			float f = ((i >> 0) % 2 - 0.5F) * this.width * 0.9F;
			float g = ((i >> 1) % 2 - 0.5F) * 0.1F;
			float h = ((i >> 2) % 2 - 0.5F) * this.width * 0.9F;
			int j = MathHelper.floor(this.x + f);
			int k = MathHelper.floor(this.y + this.getEyeHeight() + g);
			int l = MathHelper.floor(this.z + h);
			if (this.world.shouldSuffocate(j, k, l)) {
				return true;
			}
		}

		return false;
	}

	public boolean interact(PlayerEntity player) {
		return false;
	}

	public Box getCollisionAgainstShape(Entity other) {
		return null;
	}

	public void tickRiding() {
		if (this.vehicle.dead) {
			this.vehicle = null;
		} else {
			this.velocityX = 0.0;
			this.velocityY = 0.0;
			this.velocityZ = 0.0;
			this.tick();
			if (this.vehicle != null) {
				this.vehicle.updatePassengerPosition();
				this.vehicleYawDelta = this.vehicleYawDelta + (this.vehicle.yaw - this.vehicle.prevYaw);
				this.vehiclePitchDelta = this.vehiclePitchDelta + (this.vehicle.pitch - this.vehicle.prevPitch);

				while (this.vehicleYawDelta >= 180.0) {
					this.vehicleYawDelta -= 360.0;
				}

				while (this.vehicleYawDelta < -180.0) {
					this.vehicleYawDelta += 360.0;
				}

				while (this.vehiclePitchDelta >= 180.0) {
					this.vehiclePitchDelta -= 360.0;
				}

				while (this.vehiclePitchDelta < -180.0) {
					this.vehiclePitchDelta += 360.0;
				}

				double d = this.vehicleYawDelta * 0.5;
				double e = this.vehiclePitchDelta * 0.5;
				float f = 10.0F;
				if (d > f) {
					d = f;
				}

				if (d < -f) {
					d = -f;
				}

				if (e > f) {
					e = f;
				}

				if (e < -f) {
					e = -f;
				}

				this.vehicleYawDelta -= d;
				this.vehiclePitchDelta -= e;
				this.yaw = (float)(this.yaw + d);
				this.pitch = (float)(this.pitch + e);
			}
		}
	}

	public void updatePassengerPosition() {
		this.passenger.setPosition(this.x, this.y + this.getPassengerRidingHeight() + this.passenger.getStandingEyeHeight(), this.z);
	}

	public double getStandingEyeHeight() {
		return this.standingEyeHeight;
	}

	public double getPassengerRidingHeight() {
		return this.height * 0.75;
	}

	public void setVehicle(Entity entity) {
		this.vehiclePitchDelta = 0.0;
		this.vehicleYawDelta = 0.0;
		if (entity == null) {
			if (this.vehicle != null) {
				this.setPositionAndAnglesKeepPrevAngles(this.vehicle.x, this.vehicle.boundingBox.minY + this.vehicle.height, this.vehicle.z, this.yaw, this.pitch);
				this.vehicle.passenger = null;
			}

			this.vehicle = null;
		} else if (this.vehicle == entity) {
			this.vehicle.passenger = null;
			this.vehicle = null;
			this.setPositionAndAnglesKeepPrevAngles(entity.x, entity.boundingBox.minY + entity.height, entity.z, this.yaw, this.pitch);
		} else {
			if (this.vehicle != null) {
				this.vehicle.passenger = null;
			}

			if (entity.passenger != null) {
				entity.passenger.vehicle = null;
			}

			this.vehicle = entity;
			entity.passenger = this;
		}
	}

	@Environment(EnvType.CLIENT)
	public void setPositionAndAnglesAvoidEntities(double x, double y, double z, float pitch, float yaw, int interpolationSteps) {
		this.setPosition(x, y, z);
		this.setRotation(pitch, yaw);
		List list = this.world.getEntityCollisions(this, this.boundingBox.contract(0.03125, 0.0, 0.03125));
		if (list.size() > 0) {
			double d = 0.0;

			for (int i = 0; i < list.size(); i++) {
				Box box = (Box)list.get(i);
				if (box.maxY > d) {
					d = box.maxY;
				}
			}

			y += d - this.boundingBox.minY;
			this.setPosition(x, y, z);
		}
	}

	@Environment(EnvType.CLIENT)
	public float getTargetingMargin() {
		return 0.1F;
	}

	public Vec3d getLookVector() {
		return null;
	}

	public void tickPortalCooldown() {
	}

	@Environment(EnvType.CLIENT)
	public void setVelocityClient(double x, double y, double z) {
		this.velocityX = x;
		this.velocityY = y;
		this.velocityZ = z;
	}

	@Environment(EnvType.CLIENT)
	public void processServerEntityStatus(byte status) {
	}

	@Environment(EnvType.CLIENT)
	public void animateHurt() {
	}

	@Environment(EnvType.CLIENT)
	public void updateCapeUrl() {
	}

	@Environment(EnvType.CLIENT)
	public void setEquipmentStack(int armorSlot, int itemId, int meta) {
	}

	@Environment(EnvType.CLIENT)
	public boolean isOnFire() {
		return this.fireTicks > 0 || this.getFlag(0);
	}

	@Environment(EnvType.CLIENT)
	public boolean hasVehicle() {
		return this.vehicle != null || this.getFlag(2);
	}

	@Environment(EnvType.SERVER)
	public ItemStack[] getEquipment() {
		return null;
	}

	public boolean isSneaking() {
		return this.getFlag(1);
	}

	@Environment(EnvType.SERVER)
	public void setSneaking(boolean sneaking) {
		this.setFlag(1, (boolean)sneaking);
	}

	protected boolean getFlag(int index) {
		return (this.dataTracker.getByte(0) & 1 << index) != 0;
	}

	protected void setFlag(int index, boolean value) {
		int i = this.dataTracker.getByte(0);
		if (value) {
			this.dataTracker.set(0, (byte)(i | 1 << index));
		} else {
			this.dataTracker.set(0, (byte)(i & ~(1 << index)));
		}
	}

	public void onStruckByLightning(LightningEntity lightning) {
		this.damage(5);
		this.fireTicks++;
		if (this.fireTicks == 0) {
			this.fireTicks = 300;
		}
	}

	public void onKilledOther(LivingEntity other) {
	}

	protected boolean pushOutOfBlock(double x, double y, double z) {
		int i = MathHelper.floor(x);
		int j = MathHelper.floor(y);
		int k = MathHelper.floor(z);
		double d = x - i;
		double e = y - j;
		double f9 = z - k;
		if (this.world.shouldSuffocate(i, j, k)) {
			int l = !this.world.shouldSuffocate(i - 1, j, k) ? 1 : 0;
			int m = !this.world.shouldSuffocate(i + 1, j, k) ? 1 : 0;
			int n = !this.world.shouldSuffocate(i, j - 1, k) ? 1 : 0;
			int o = !this.world.shouldSuffocate(i, j + 1, k) ? 1 : 0;
			int p = !this.world.shouldSuffocate(i, j, k - 1) ? 1 : 0;
			int q = !this.world.shouldSuffocate(i, j, k + 1) ? 1 : 0;
			int r = -1;
			double g = 9999.0;
			if (l != 0 && d < g) {
				g = d;
				r = 0;
			}

			if (m != 0 && 1.0 - d < g) {
				g = 1.0 - d;
				r = 1;
			}

			if (n != 0 && e < g) {
				g = e;
				r = 2;
			}

			if (o != 0 && 1.0 - e < g) {
				g = 1.0 - e;
				r = 3;
			}

			if (p != 0 && f9 < g) {
				g = f9;
				r = 4;
			}

			if (q != 0 && 1.0 - f9 < g) {
				g = 1.0 - f9;
				r = 5;
			}

			float f18 = this.random.nextFloat() * 0.2F + 0.1F;
			if (r == 0) {
				this.velocityX = -f18;
			}

			if (r == 1) {
				this.velocityX = f18;
			}

			if (r == 2) {
				this.velocityY = -f18;
			}

			if (r == 3) {
				this.velocityY = f18;
			}

			if (r == 4) {
				this.velocityZ = -f18;
			}

			if (r == 5) {
				this.velocityZ = f18;
			}
		}

		return false;
	}
}
