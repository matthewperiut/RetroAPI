package net.minecraft.entity.projectile;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class ArrowEntity extends Entity {
	private int blockX = -1;
	private int blockY = -1;
	private int blockZ = -1;
	private int blockId = 0;
	private int blockMeta = 0;
	private boolean inGround = false;
	public boolean pickupAllowed = false;
	public int shake = 0;
	public LivingEntity owner;
	private int life;
	private int inAirTime = 0;

	public ArrowEntity(World world) {
		super(world);
		this.setBoundingBoxSpacing(0.5F, 0.5F);
	}

	public ArrowEntity(World world, double x, double y, double z) {
		super(world);
		this.setBoundingBoxSpacing(0.5F, 0.5F);
		this.setPosition(x, y, z);
		this.standingEyeHeight = 0.0F;
	}

	public ArrowEntity(World world, LivingEntity owner) {
		super(world);
		this.owner = owner;
		this.pickupAllowed = owner instanceof PlayerEntity;
		this.setBoundingBoxSpacing(0.5F, 0.5F);
		this.setPositionAndAnglesKeepPrevAngles(owner.x, owner.y + owner.getEyeHeight(), owner.z, owner.yaw, owner.pitch);
		this.x = this.x - MathHelper.cos(this.yaw / 180.0F * (float) Math.PI) * 0.16F;
		this.y -= 0.1F;
		this.z = this.z - MathHelper.sin(this.yaw / 180.0F * (float) Math.PI) * 0.16F;
		this.setPosition(this.x, this.y, this.z);
		this.standingEyeHeight = 0.0F;
		this.velocityX = -MathHelper.sin(this.yaw / 180.0F * (float) Math.PI) * MathHelper.cos(this.pitch / 180.0F * (float) Math.PI);
		this.velocityZ = MathHelper.cos(this.yaw / 180.0F * (float) Math.PI) * MathHelper.cos(this.pitch / 180.0F * (float) Math.PI);
		this.velocityY = -MathHelper.sin(this.pitch / 180.0F * (float) Math.PI);
		this.setVelocity(this.velocityX, this.velocityY, this.velocityZ, 1.5F, 1.0F);
	}

	@Override
	protected void initDataTracker() {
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
		this.life = 0;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setVelocityClient(double x, double y, double z) {
		this.velocityX = x;
		this.velocityY = y;
		this.velocityZ = z;
		if (this.prevPitch == 0.0F && this.prevYaw == 0.0F) {
			float f = MathHelper.sqrt(x * x + z * z);
			this.prevYaw = this.yaw = (float)(Math.atan2(x, z) * 180.0 / (float) Math.PI);
			this.prevPitch = this.pitch = (float)(Math.atan2(y, f) * 180.0 / (float) Math.PI);
			this.prevPitch = this.pitch;
			this.prevYaw = this.yaw;
			this.setPositionAndAnglesKeepPrevAngles(this.x, this.y, this.z, this.yaw, this.pitch);
			this.life = 0;
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (this.prevPitch == 0.0F && this.prevYaw == 0.0F) {
			float f = MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
			this.prevYaw = this.yaw = (float)(Math.atan2(this.velocityX, this.velocityZ) * 180.0 / (float) Math.PI);
			this.prevPitch = this.pitch = (float)(Math.atan2(this.velocityY, f) * 180.0 / (float) Math.PI);
		}

		int i2 = this.world.getBlockId(this.blockX, this.blockY, this.blockZ);
		if (i2 > 0) {
			Block.BLOCKS[i2].updateBoundingBox(this.world, this.blockX, this.blockY, this.blockZ);
			Box box4 = Block.BLOCKS[i2].getCollisionShape(this.world, this.blockX, this.blockY, this.blockZ);
			if (box4 != null && box4.contains(Vec3d.createCached(this.x, this.y, this.z))) {
				this.inGround = true;
			}
		}

		if (this.shake > 0) {
			this.shake--;
		}

		if (this.inGround) {
			i2 = this.world.getBlockId(this.blockX, this.blockY, this.blockZ);
			int j5 = this.world.getBlockMeta(this.blockX, this.blockY, this.blockZ);
			if (i2 == this.blockId && j5 == this.blockMeta) {
				this.life++;
				if (this.life == 1200) {
					this.markDead();
				}
			} else {
				this.inGround = false;
				this.velocityX = this.velocityX * (this.random.nextFloat() * 0.2F);
				this.velocityY = this.velocityY * (this.random.nextFloat() * 0.2F);
				this.velocityZ = this.velocityZ * (this.random.nextFloat() * 0.2F);
				this.life = 0;
				this.inAirTime = 0;
			}
		} else {
			this.inAirTime++;
			Vec3d vec3d3 = Vec3d.createCached(this.x, this.y, this.z);
			Vec3d vec3d6 = Vec3d.createCached(this.x + this.velocityX, this.y + this.velocityY, this.z + this.velocityZ);
			HitResult hitResult7 = this.world.raycast(vec3d3, vec3d6, false, true);
			Vec3d var17 = Vec3d.createCached(this.x, this.y, this.z);
			vec3d6 = Vec3d.createCached(this.x + this.velocityX, this.y + this.velocityY, this.z + this.velocityZ);
			if (hitResult7 != null) {
				vec3d6 = Vec3d.createCached(hitResult7.pos.x, hitResult7.pos.y, hitResult7.pos.z);
			}

			Object object = null;
			List list = this.world.getEntities(this, this.boundingBox.stretch(this.velocityX, this.velocityY, this.velocityZ).expand(1.0, 1.0, 1.0));
			double d = 0.0;

			for (int k12 = 0; k12 < list.size(); k12++) {
				Entity entity15 = (Entity)list.get(k12);
				if (entity15.isCollidable() && (entity15 != this.owner || this.inAirTime >= 5)) {
					float j17 = 0.3F;
					Box box19 = entity15.boundingBox.expand(j17, j17, j17);
					HitResult hitResult21 = box19.raycast(var17, vec3d6);
					if (hitResult21 != null) {
						double e = var17.distanceTo(hitResult21.pos);
						if (e < d || d == 0.0) {
							object = entity15;
							d = e;
						}
					}
				}
			}

			if (object != null) {
				hitResult7 = new HitResult((Entity)object);
			}

			if (hitResult7 != null) {
				if (hitResult7.entity != null) {
					if (hitResult7.entity.damage(this.owner, 4)) {
						this.world.playSound(this, "random.drr", 1.0F, 1.2F / (this.random.nextFloat() * 0.2F + 0.9F));
						this.markDead();
					} else {
						this.velocityX *= -0.1F;
						this.velocityY *= -0.1F;
						this.velocityZ *= -0.1F;
						this.yaw += 180.0F;
						this.prevYaw += 180.0F;
						this.inAirTime = 0;
					}
				} else {
					this.blockX = hitResult7.blockX;
					this.blockY = hitResult7.blockY;
					this.blockZ = hitResult7.blockZ;
					this.blockId = this.world.getBlockId(this.blockX, this.blockY, this.blockZ);
					this.blockMeta = this.world.getBlockMeta(this.blockX, this.blockY, this.blockZ);
					this.velocityX = (float)(hitResult7.pos.x - this.x);
					this.velocityY = (float)(hitResult7.pos.y - this.y);
					this.velocityZ = (float)(hitResult7.pos.z - this.z);
					float g = MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityY * this.velocityY + this.velocityZ * this.velocityZ);
					this.x = this.x - this.velocityX / g * 0.05F;
					this.y = this.y - this.velocityY / g * 0.05F;
					this.z = this.z - this.velocityZ / g * 0.05F;
					this.world.playSound(this, "random.drr", 1.0F, 1.2F / (this.random.nextFloat() * 0.2F + 0.9F));
					this.inGround = true;
					this.shake = 7;
				}
			}

			this.x = this.x + this.velocityX;
			this.y = this.y + this.velocityY;
			this.z = this.z + this.velocityZ;
			float h = MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
			this.yaw = (float)(Math.atan2(this.velocityX, this.velocityZ) * 180.0 / (float) Math.PI);
			this.pitch = (float)(Math.atan2(this.velocityY, h) * 180.0 / (float) Math.PI);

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
			float i16 = 0.99F;
			float k18 = 0.03F;
			if (this.isSubmergedInWater()) {
				for (int l20 = 0; l20 < 4; l20++) {
					float l22 = 0.25F;
					this.world
						.addParticle(
							"bubble", this.x - this.velocityX * l22, this.y - this.velocityY * l22, this.z - this.velocityZ * l22, this.velocityX, this.velocityY, this.velocityZ
						);
				}

				i16 = 0.8F;
			}

			this.velocityX *= i16;
			this.velocityY *= i16;
			this.velocityZ *= i16;
			this.velocityY -= k18;
			this.setPosition(this.x, this.y, this.z);
		}
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		nbt.putShort("xTile", (short)this.blockX);
		nbt.putShort("yTile", (short)this.blockY);
		nbt.putShort("zTile", (short)this.blockZ);
		nbt.putByte("inTile", (byte)this.blockId);
		nbt.putByte("inData", (byte)this.blockMeta);
		nbt.putByte("shake", (byte)this.shake);
		nbt.putByte("inGround", (byte)(this.inGround ? 1 : 0));
		nbt.putBoolean("player", this.pickupAllowed);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		this.blockX = nbt.getShort("xTile");
		this.blockY = nbt.getShort("yTile");
		this.blockZ = nbt.getShort("zTile");
		this.blockId = nbt.getByte("inTile") & 255;
		this.blockMeta = nbt.getByte("inData") & 255;
		this.shake = nbt.getByte("shake") & 255;
		this.inGround = nbt.getByte("inGround") == 1;
		this.pickupAllowed = nbt.getBoolean("player");
	}

	@Override
	public void onPlayerInteraction(PlayerEntity player) {
		if (!this.world.isRemote) {
			if (this.inGround && this.pickupAllowed && this.shake <= 0 && player.inventory.addStack(new ItemStack(Item.ARROW, 1))) {
				this.world.playSound(this, "random.pop", 0.2F, ((this.random.nextFloat() - this.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
				player.sendPickup(this, 1);
				this.markDead();
			}
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getShadowRadius() {
		return 0.0F;
	}
}
