package net.minecraft.entity.vehicle;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.RailBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class MinecartEntity extends Entity implements Inventory {
	private ItemStack[] inventory = new ItemStack[36];
	public int damageWobbleStrength = 0;
	public int damageWobbleTicks = 0;
	public int damageWobbleSide = 1;
	private boolean yawFlipped = false;
	public int type;
	public int fuel;
	public double pushX;
	public double pushZ;
	private static final int[][][] ADJACENT_RAIL_POSITIONS_BY_SHAPE = new int[][][]{
		{{0, 0, -1}, {0, 0, 1}},
		{{-1, 0, 0}, {1, 0, 0}},
		{{-1, -1, 0}, {1, 0, 0}},
		{{-1, 0, 0}, {1, -1, 0}},
		{{0, 0, -1}, {0, -1, 1}},
		{{0, -1, -1}, {0, 0, 1}},
		{{0, 0, 1}, {1, 0, 0}},
		{{0, 0, 1}, {-1, 0, 0}},
		{{0, 0, -1}, {-1, 0, 0}},
		{{0, 0, -1}, {1, 0, 0}}
	};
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

	public MinecartEntity(World world) {
		super(world);
		this.blocksSameBlockSpawning = true;
		this.setBoundingBoxSpacing(0.98F, 0.7F);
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
		return null;
	}

	@Override
	public boolean isPushable() {
		return true;
	}

	public MinecartEntity(World world, double x, double y, double z, int type) {
		this(world);
		this.setPosition(x, y + this.standingEyeHeight, z);
		this.velocityX = 0.0;
		this.velocityY = 0.0;
		this.velocityZ = 0.0;
		this.prevX = x;
		this.prevY = y;
		this.prevZ = z;
		this.type = type;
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
			this.scheduleVelocityUpdate();
			this.damageWobbleStrength += amount * 10;
			if (this.damageWobbleStrength > 40) {
				if (this.passenger != null) {
					this.passenger.setVehicle(this);
				}

				this.markDead();
				this.dropItem(Item.MINECART.id, 1, 0.0F);
				if (this.type == 1) {
					MinecartEntity minecartEntity = this;

					for (int i4 = 0; i4 < minecartEntity.size(); i4++) {
						ItemStack itemStack = minecartEntity.getStack(i4);
						if (itemStack != null) {
							float f = this.random.nextFloat() * 0.8F + 0.1F;
							float g = this.random.nextFloat() * 0.8F + 0.1F;
							float h = this.random.nextFloat() * 0.8F + 0.1F;

							while (itemStack.count > 0) {
								int j = this.random.nextInt(21) + 10;
								if (j > itemStack.count) {
									j = itemStack.count;
								}

								itemStack.count -= j;
								ItemEntity itemEntity = new ItemEntity(this.world, this.x + f, this.y + g, this.z + h, new ItemStack(itemStack.itemId, j, itemStack.getDamage()));
								float i11 = 0.05F;
								itemEntity.velocityX = (float)this.random.nextGaussian() * i11;
								itemEntity.velocityY = (float)this.random.nextGaussian() * i11 + 0.2F;
								itemEntity.velocityZ = (float)this.random.nextGaussian() * i11;
								this.world.spawnEntity(itemEntity);
							}
						}
					}

					this.dropItem(Block.CHEST.id, 1, 0.0F);
				} else if (this.type == 2) {
					this.dropItem(Block.FURNACE.id, 1, 0.0F);
				}
			}

			return true;
		} else {
			return true;
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void animateHurt() {
		System.out.println("Animating hurt");
		this.damageWobbleSide = -this.damageWobbleSide;
		this.damageWobbleTicks = 10;
		this.damageWobbleStrength = this.damageWobbleStrength + this.damageWobbleStrength * 10;
	}

	@Override
	public boolean isCollidable() {
		return !this.dead;
	}

	@Override
	public void markDead() {
		for (int i1 = 0; i1 < this.size(); i1++) {
			ItemStack itemStack = this.getStack(i1);
			if (itemStack != null) {
				float f = this.random.nextFloat() * 0.8F + 0.1F;
				float g = this.random.nextFloat() * 0.8F + 0.1F;
				float h = this.random.nextFloat() * 0.8F + 0.1F;

				while (itemStack.count > 0) {
					int j = this.random.nextInt(21) + 10;
					if (j > itemStack.count) {
						j = itemStack.count;
					}

					itemStack.count -= j;
					ItemEntity itemEntity = new ItemEntity(this.world, this.x + f, this.y + g, this.z + h, new ItemStack(itemStack.itemId, j, itemStack.getDamage()));
					float i8 = 0.05F;
					itemEntity.velocityX = (float)this.random.nextGaussian() * i8;
					itemEntity.velocityY = (float)this.random.nextGaussian() * i8 + 0.2F;
					itemEntity.velocityZ = (float)this.random.nextGaussian() * i8;
					this.world.spawnEntity(itemEntity);
				}
			}
		}

		super.markDead();
	}

	@Override
	public void tick() {
		if (this.damageWobbleTicks > 0) {
			this.damageWobbleTicks--;
		}

		if (this.damageWobbleStrength > 0) {
			this.damageWobbleStrength--;
		}

		if (this.world.isRemote && this.clientInterpolationSteps > 0) {
			if (this.clientInterpolationSteps > 0) {
				double d = this.x + (this.clientX - this.x) / this.clientInterpolationSteps;
				double e = this.y + (this.clientY - this.y) / this.clientInterpolationSteps;
				double g = this.z + (this.clientZ - this.z) / this.clientInterpolationSteps;
				double h = this.clientPitch - this.yaw;

				while (h < -180.0) {
					h += 360.0;
				}

				while (h >= 180.0) {
					h -= 360.0;
				}

				this.yaw = (float)(this.yaw + h / this.clientInterpolationSteps);
				this.pitch = (float)(this.pitch + (this.clientYaw - this.pitch) / this.clientInterpolationSteps);
				this.clientInterpolationSteps--;
				this.setPosition(d, e, g);
				this.setRotation(this.yaw, this.pitch);
			} else {
				this.setPosition(this.x, this.y, this.z);
				this.setRotation(this.yaw, this.pitch);
			}
		} else {
			this.prevX = this.x;
			this.prevY = this.y;
			this.prevZ = this.z;
			this.velocityY -= 0.04F;
			int i2 = MathHelper.floor(this.x);
			int j3 = MathHelper.floor(this.y);
			int k5 = MathHelper.floor(this.z);
			if (RailBlock.isRail(this.world, i2, j3 - 1, k5)) {
				j3--;
			}

			double f = 0.4;
			int l8 = 0;
			double i10 = 0.0078125;
			int m11 = this.world.getBlockId(i2, j3, k5);
			if (RailBlock.isRail(m11)) {
				Vec3d vec3d12 = this.snapPositionToRail(this.x, this.y, this.z);
				int n14 = this.world.getBlockMeta(i2, j3, k5);
				this.y = j3;
				int o15 = 0;
				int p17 = 0;
				if (m11 == Block.POWERED_RAIL.id) {
					o15 = (n14 & 8) != 0 ? 1 : 0;
					p17 = o15 == 0 ? 1 : 0;
				}

				if (((RailBlock)Block.BLOCKS[m11]).isAlwaysStraight()) {
					n14 &= 7;
				}

				if (n14 >= 2 && n14 <= 5) {
					this.y = j3 + 1;
				}

				if (n14 == 2) {
					this.velocityX -= i10;
				}

				if (n14 == 3) {
					this.velocityX += i10;
				}

				if (n14 == 4) {
					this.velocityZ += i10;
				}

				if (n14 == 5) {
					this.velocityZ -= i10;
				}

				int[][] is = ADJACENT_RAIL_POSITIONS_BY_SHAPE[n14];
				double m20 = is[1][0] - is[0][0];
				double n22 = is[1][2] - is[0][2];
				double o25 = Math.sqrt(m20 * m20 + n22 * n22);
				double p26 = this.velocityX * m20 + this.velocityZ * n22;
				if (p26 < 0.0) {
					m20 = -m20;
					n22 = -n22;
				}

				double q27 = Math.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
				this.velocityX = q27 * m20 / o25;
				this.velocityZ = q27 * n22 / o25;
				if (p17 != 0) {
					double r28 = Math.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
					if (r28 < 0.03) {
						this.velocityX *= 0.0;
						this.velocityY *= 0.0;
						this.velocityZ *= 0.0;
					} else {
						this.velocityX *= 0.5;
						this.velocityY *= 0.0;
						this.velocityZ *= 0.5;
					}
				}

				double s29 = 0.0;
				double t = i2 + 0.5 + is[0][0] * 0.5;
				double u = k5 + 0.5 + is[0][2] * 0.5;
				double v = i2 + 0.5 + is[1][0] * 0.5;
				double w = k5 + 0.5 + is[1][2] * 0.5;
				m20 = v - t;
				n22 = w - u;
				if (m20 == 0.0) {
					this.x = i2 + 0.5;
					s29 = this.z - k5;
				} else if (n22 == 0.0) {
					this.z = k5 + 0.5;
					s29 = this.x - i2;
				} else {
					double x = this.x - t;
					double z = this.z - u;
					double b = (x * m20 + z * n22) * 2.0;
					s29 = b;
				}

				this.x = t + m20 * s29;
				this.z = u + n22 * s29;
				this.setPosition(this.x, this.y + this.standingEyeHeight, this.z);
				double y = this.velocityX;
				double a = this.velocityZ;
				if (this.passenger != null) {
					y *= 0.75;
					a *= 0.75;
				}

				if (y < -f) {
					y = -f;
				}

				if (y > f) {
					y = f;
				}

				if (a < -f) {
					a = -f;
				}

				if (a > f) {
					a = f;
				}

				this.move(y, 0.0, a);
				if (is[0][1] != 0 && MathHelper.floor(this.x) - i2 == is[0][0] && MathHelper.floor(this.z) - k5 == is[0][2]) {
					this.setPosition(this.x, this.y + is[0][1], this.z);
				} else if (is[1][1] != 0 && MathHelper.floor(this.x) - i2 == is[1][0] && MathHelper.floor(this.z) - k5 == is[1][2]) {
					this.setPosition(this.x, this.y + is[1][1], this.z);
				}

				if (this.passenger != null) {
					this.velocityX *= 0.997F;
					this.velocityY *= 0.0;
					this.velocityZ *= 0.997F;
				} else {
					if (this.type == 2) {
						double c = MathHelper.sqrt(this.pushX * this.pushX + this.pushZ * this.pushZ);
						if (c > 0.01) {
							l8 = 1;
							this.pushX /= c;
							this.pushZ /= c;
							double de = 0.04;
							this.velocityX *= 0.8F;
							this.velocityY *= 0.0;
							this.velocityZ *= 0.8F;
							this.velocityX = this.velocityX + this.pushX * de;
							this.velocityZ = this.velocityZ + this.pushZ * de;
						} else {
							this.velocityX *= 0.9F;
							this.velocityY *= 0.0;
							this.velocityZ *= 0.9F;
						}
					}

					this.velocityX *= 0.96F;
					this.velocityY *= 0.0;
					this.velocityZ *= 0.96F;
				}

				Vec3d vec3d40 = this.snapPositionToRail(this.x, this.y, this.z);
				if (vec3d40 != null && vec3d12 != null) {
					double dd = (vec3d12.y - vec3d40.y) * 0.05;
					q27 = Math.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
					if (q27 > 0.0) {
						this.velocityX = this.velocityX / q27 * (q27 + dd);
						this.velocityZ = this.velocityZ / q27 * (q27 + dd);
					}

					this.setPosition(this.x, vec3d40.y, this.z);
				}

				int r42 = MathHelper.floor(this.x);
				int s44 = MathHelper.floor(this.z);
				if (r42 != i2 || s44 != k5) {
					q27 = Math.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
					this.velocityX = q27 * (r42 - i2);
					this.velocityZ = q27 * (s44 - k5);
				}

				if (this.type == 2) {
					double df = MathHelper.sqrt(this.pushX * this.pushX + this.pushZ * this.pushZ);
					if (df > 0.01 && this.velocityX * this.velocityX + this.velocityZ * this.velocityZ > 0.001) {
						this.pushX /= df;
						this.pushZ /= df;
						if (this.pushX * this.velocityX + this.pushZ * this.velocityZ < 0.0) {
							this.pushX = 0.0;
							this.pushZ = 0.0;
						} else {
							this.pushX = this.velocityX;
							this.pushZ = this.velocityZ;
						}
					}
				}

				if (o15 != 0) {
					double dg = Math.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
					if (dg > 0.01) {
						double dh = 0.06;
						this.velocityX = this.velocityX + this.velocityX / dg * dh;
						this.velocityZ = this.velocityZ + this.velocityZ / dg * dh;
					} else if (n14 == 1) {
						if (this.world.shouldSuffocate(i2 - 1, j3, k5)) {
							this.velocityX = 0.02;
						} else if (this.world.shouldSuffocate(i2 + 1, j3, k5)) {
							this.velocityX = -0.02;
						}
					} else if (n14 == 0) {
						if (this.world.shouldSuffocate(i2, j3, k5 - 1)) {
							this.velocityZ = 0.02;
						} else if (this.world.shouldSuffocate(i2, j3, k5 + 1)) {
							this.velocityZ = -0.02;
						}
					}
				}
			} else {
				if (this.velocityX < -f) {
					this.velocityX = -f;
				}

				if (this.velocityX > f) {
					this.velocityX = f;
				}

				if (this.velocityZ < -f) {
					this.velocityZ = -f;
				}

				if (this.velocityZ > f) {
					this.velocityZ = f;
				}

				if (this.onGround) {
					this.velocityX *= 0.5;
					this.velocityY *= 0.5;
					this.velocityZ *= 0.5;
				}

				this.move(this.velocityX, this.velocityY, this.velocityZ);
				if (!this.onGround) {
					this.velocityX *= 0.95F;
					this.velocityY *= 0.95F;
					this.velocityZ *= 0.95F;
				}
			}

			this.pitch = 0.0F;
			double j13 = this.prevX - this.x;
			double k16 = this.prevZ - this.z;
			if (j13 * j13 + k16 * k16 > 0.001) {
				this.yaw = (float)(Math.atan2(k16, j13) * 180.0 / Math.PI);
				if (this.yawFlipped) {
					this.yaw += 180.0F;
				}
			}

			double l19 = this.yaw - this.prevYaw;

			while (l19 >= 180.0) {
				l19 -= 360.0;
			}

			while (l19 < -180.0) {
				l19 += 360.0;
			}

			if (l19 < -170.0 || l19 >= 170.0) {
				this.yaw += 180.0F;
				this.yawFlipped = !this.yawFlipped;
			}

			this.setRotation(this.yaw, this.pitch);
			List list = this.world.getEntities(this, this.boundingBox.expand(0.2F, 0.0, 0.2F));
			if (list != null && list.size() > 0) {
				for (int q23 = 0; q23 < list.size(); q23++) {
					Entity entity = (Entity)list.get(q23);
					if (entity != this.passenger && entity.isPushable() && entity instanceof MinecartEntity) {
						entity.onCollision(this);
					}
				}
			}

			if (this.passenger != null && this.passenger.dead) {
				this.passenger = null;
			}

			if (l8 != 0 && this.random.nextInt(4) == 0) {
				this.fuel--;
				if (this.fuel < 0) {
					this.pushX = this.pushZ = 0.0;
				}

				this.world.addParticle("largesmoke", this.x, this.y + 0.8, this.z, 0.0, 0.0, 0.0);
			}
		}
	}

	@Environment(EnvType.CLIENT)
	public Vec3d snapPositionToRailWithOffset(double x, double y, double z, double offset) {
		int i = MathHelper.floor(x);
		int j = MathHelper.floor(y);
		int k = MathHelper.floor(z);
		if (RailBlock.isRail(this.world, i, j - 1, k)) {
			j--;
		}

		int l = this.world.getBlockId(i, j, k);
		if (!RailBlock.isRail(l)) {
			return null;
		}

		int m = this.world.getBlockMeta(i, j, k);
		if (((RailBlock)Block.BLOCKS[l]).isAlwaysStraight()) {
			m &= 7;
		}

		y = j;
		if (m >= 2 && m <= 5) {
			y = j + 1;
		}

		int[][] is = ADJACENT_RAIL_POSITIONS_BY_SHAPE[m];
		double d = is[1][0] - is[0][0];
		double e = is[1][2] - is[0][2];
		double f = Math.sqrt(d * d + e * e);
		d /= f;
		e /= f;
		x += d * offset;
		z += e * offset;
		if (is[0][1] != 0 && MathHelper.floor(x) - i == is[0][0] && MathHelper.floor(z) - k == is[0][2]) {
			y += is[0][1];
		} else if (is[1][1] != 0 && MathHelper.floor(x) - i == is[1][0] && MathHelper.floor(z) - k == is[1][2]) {
			y += is[1][1];
		}

		return this.snapPositionToRail(x, y, z);
	}

	public Vec3d snapPositionToRail(double x, double y, double z) {
		int i4 = MathHelper.floor(x);
		int j5 = MathHelper.floor(y);
		int k6 = MathHelper.floor(z);
		if (RailBlock.isRail(this.world, i4, j5 - 1, k6)) {
			j5--;
		}

		int l7 = this.world.getBlockId(i4, j5, k6);
		if (RailBlock.isRail(l7)) {
			int m8 = this.world.getBlockMeta(i4, j5, k6);
			y = j5;
			if (((RailBlock)Block.BLOCKS[l7]).isAlwaysStraight()) {
				m8 &= 7;
			}

			if (m8 >= 2 && m8 <= 5) {
				y = j5 + 1;
			}

			int[][] is = ADJACENT_RAIL_POSITIONS_BY_SHAPE[m8];
			double d = 0.0;
			double e = i4 + 0.5 + is[0][0] * 0.5;
			double f = j5 + 0.5 + is[0][1] * 0.5;
			double g = k6 + 0.5 + is[0][2] * 0.5;
			double h = i4 + 0.5 + is[1][0] * 0.5;
			double i15 = j5 + 0.5 + is[1][1] * 0.5;
			double j16 = k6 + 0.5 + is[1][2] * 0.5;
			double k17 = h - e;
			double l18 = (i15 - f) * 2.0;
			double m19 = j16 - g;
			if (k17 == 0.0) {
				x = i4 + 0.5;
				d = z - k6;
			} else if (m19 == 0.0) {
				z = k6 + 0.5;
				d = x - i4;
			} else {
				double n = x - e;
				double o = z - g;
				double p = (n * k17 + o * m19) * 2.0;
				d = p;
			}

			x = e + k17 * d;
			y = f + l18 * d;
			z = g + m19 * d;
			if (l18 < 0.0) {
				y++;
			}

			if (l18 > 0.0) {
				y += 0.5;
			}

			return Vec3d.createCached(x, y, z);
		} else {
			return null;
		}
	}

	@Override
	protected void writeNbt(NbtCompound nbt) {
		nbt.putInt("Type", this.type);
		if (this.type == 2) {
			nbt.putDouble("PushX", this.pushX);
			nbt.putDouble("PushZ", this.pushZ);
			nbt.putShort("Fuel", (short)this.fuel);
		} else if (this.type == 1) {
			NbtList nbtList = new NbtList();

			for (int i = 0; i < this.inventory.length; i++) {
				if (this.inventory[i] != null) {
					NbtCompound nbtCompound = new NbtCompound();
					nbtCompound.putByte("Slot", (byte)i);
					this.inventory[i].writeNbt(nbtCompound);
					nbtList.add(nbtCompound);
				}
			}

			nbt.put("Items", nbtList);
		}
	}

	@Override
	protected void readNbt(NbtCompound nbt) {
		this.type = nbt.getInt("Type");
		if (this.type == 2) {
			this.pushX = nbt.getDouble("PushX");
			this.pushZ = nbt.getDouble("PushZ");
			this.fuel = nbt.getShort("Fuel");
		} else if (this.type == 1) {
			NbtList nbtList = nbt.getList("Items");
			this.inventory = new ItemStack[this.size()];

			for (int i = 0; i < nbtList.size(); i++) {
				NbtCompound nbtCompound = (NbtCompound)nbtList.get(i);
				int j = nbtCompound.getByte("Slot") & 255;
				if (j >= 0 && j < this.inventory.length) {
					this.inventory[j] = new ItemStack(nbtCompound);
				}
			}
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getShadowRadius() {
		return 0.0F;
	}

	@Override
	public void onCollision(Entity otherEntity) {
		if (!this.world.isRemote) {
			if (otherEntity != this.passenger) {
				if (otherEntity instanceof LivingEntity
					&& !(otherEntity instanceof PlayerEntity)
					&& this.type == 0
					&& this.velocityX * this.velocityX + this.velocityZ * this.velocityZ > 0.01
					&& this.passenger == null
					&& otherEntity.vehicle == null) {
					otherEntity.setVehicle(this);
				}

				double d = otherEntity.x - this.x;
				double e = otherEntity.z - this.z;
				double f = d * d + e * e;
				if (f >= 1.0E-4F) {
					f = MathHelper.sqrt(f);
					d /= f;
					e /= f;
					double g = 1.0 / f;
					if (g > 1.0) {
						g = 1.0;
					}

					d *= g;
					e *= g;
					d *= 0.1F;
					e *= 0.1F;
					d *= 1.0F - this.pushSpeedReduction;
					e *= 1.0F - this.pushSpeedReduction;
					d *= 0.5;
					e *= 0.5;
					if (otherEntity instanceof MinecartEntity) {
						double h = otherEntity.x - this.x;
						double i = otherEntity.z - this.z;
						double j = h * otherEntity.velocityZ + i * otherEntity.prevX;
						j *= j;
						if (j > 5.0) {
							return;
						}

						double k = otherEntity.velocityX + this.velocityX;
						double l = otherEntity.velocityZ + this.velocityZ;
						if (((MinecartEntity)otherEntity).type == 2 && this.type != 2) {
							this.velocityX *= 0.2F;
							this.velocityZ *= 0.2F;
							this.addVelocity(otherEntity.velocityX - d, 0.0, otherEntity.velocityZ - e);
							otherEntity.velocityX *= 0.7F;
							otherEntity.velocityZ *= 0.7F;
						} else if (((MinecartEntity)otherEntity).type != 2 && this.type == 2) {
							otherEntity.velocityX *= 0.2F;
							otherEntity.velocityZ *= 0.2F;
							otherEntity.addVelocity(this.velocityX + d, 0.0, this.velocityZ + e);
							this.velocityX *= 0.7F;
							this.velocityZ *= 0.7F;
						} else {
							k /= 2.0;
							l /= 2.0;
							this.velocityX *= 0.2F;
							this.velocityZ *= 0.2F;
							this.addVelocity(k - d, 0.0, l - e);
							otherEntity.velocityX *= 0.2F;
							otherEntity.velocityZ *= 0.2F;
							otherEntity.addVelocity(k + d, 0.0, l + e);
						}
					} else {
						this.addVelocity(-d, 0.0, -e);
						otherEntity.addVelocity(d / 4.0, 0.0, e / 4.0);
					}
				}
			}
		}
	}

	@Override
	public int size() {
		return 27;
	}

	@Override
	public ItemStack getStack(int slot) {
		return this.inventory[slot];
	}

	@Override
	public ItemStack removeStack(int slot, int amount) {
		if (this.inventory[slot] != null) {
			if (this.inventory[slot].count <= amount) {
				ItemStack itemStack3 = this.inventory[slot];
				this.inventory[slot] = null;
				return itemStack3;
			}

			ItemStack itemStack4 = this.inventory[slot].split(amount);
			if (this.inventory[slot].count == 0) {
				this.inventory[slot] = null;
			}

			return itemStack4;
		} else {
			return null;
		}
	}

	@Override
	public void setStack(int slot, ItemStack stack) {
		this.inventory[slot] = stack;
		if (stack != null && stack.count > this.getMaxCountPerStack()) {
			stack.count = this.getMaxCountPerStack();
		}
	}

	@Override
	public String getName() {
		return "Minecart";
	}

	@Override
	public int getMaxCountPerStack() {
		return 64;
	}

	@Override
	public void markDirty() {
	}

	@Override
	public boolean interact(PlayerEntity player) {
		if (this.type == 0) {
			if (this.passenger != null && this.passenger instanceof PlayerEntity && this.passenger != player) {
				return true;
			}

			if (!this.world.isRemote) {
				player.setVehicle(this);
			}
		} else if (this.type == 1) {
			if (!this.world.isRemote) {
				player.openChestScreen(this);
			}
		} else if (this.type == 2) {
			ItemStack itemStack = player.inventory.getSelectedItem();
			if (itemStack != null && itemStack.itemId == Item.COAL.id) {
				if (--itemStack.count == 0) {
					player.inventory.setStack(player.inventory.selectedSlot, null);
				}

				this.fuel += 1200;
			}

			this.pushX = this.x - player.x;
			this.pushZ = this.z - player.z;
		}

		return true;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setPositionAndAnglesAvoidEntities(double x, double y, double z, float pitch, float yaw, int interpolationSteps) {
		this.clientX = x;
		this.clientY = y;
		this.clientZ = z;
		this.clientPitch = pitch;
		this.clientYaw = yaw;
		this.clientInterpolationSteps = interpolationSteps + 2;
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
	public boolean canPlayerUse(PlayerEntity player) {
		return this.dead ? false : !(player.getSquaredDistance(this) > 64.0);
	}
}
