package net.minecraft.entity.projectile.thrown;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class EggEntity extends Entity {
	private int blockX = -1;
	private int blockY = -1;
	private int blockZ = -1;
	private int blockId = 0;
	private boolean inGround = false;
	public int shake = 0;
	private LivingEntity owner;
	private int removalTimer;
	private int inAirTime = 0;

	public EggEntity(World world) {
		super(world);
		this.setBoundingBoxSpacing(0.25F, 0.25F);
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

	public EggEntity(World world, LivingEntity owner) {
		super(world);
		this.owner = owner;
		this.setBoundingBoxSpacing(0.25F, 0.25F);
		this.setPositionAndAnglesKeepPrevAngles(owner.x, owner.y + owner.getEyeHeight(), owner.z, owner.yaw, owner.pitch);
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

	public EggEntity(World world, double x, double y, double z) {
		super(world);
		this.removalTimer = 0;
		this.setBoundingBoxSpacing(0.25F, 0.25F);
		this.setPosition(x, y, z);
		this.standingEyeHeight = 0.0F;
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
	public void setVelocityClient(double x, double y, double z) {
		this.velocityX = x;
		this.velocityY = y;
		this.velocityZ = z;
		if (this.prevPitch == 0.0F && this.prevYaw == 0.0F) {
			float f = MathHelper.sqrt(x * x + z * z);
			this.prevYaw = this.yaw = (float)(Math.atan2(x, z) * 180.0 / (float) Math.PI);
			this.prevPitch = this.pitch = (float)(Math.atan2(y, f) * 180.0 / (float) Math.PI);
		}
	}

	@Override
	public void tick() {
		this.lastTickX = this.x;
		this.lastTickY = this.y;
		this.lastTickZ = this.z;
		super.tick();
		if (this.shake > 0) {
			this.shake--;
		}

		if (this.inGround) {
			int i1 = this.world.getBlockId(this.blockX, this.blockY, this.blockZ);
			if (i1 == this.blockId) {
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

		Vec3d vec3d2 = Vec3d.createCached(this.x, this.y, this.z);
		Vec3d vec3d3 = Vec3d.createCached(this.x + this.velocityX, this.y + this.velocityY, this.z + this.velocityZ);
		HitResult hitResult4 = this.world.raycast(vec3d2, vec3d3);
		vec3d2 = Vec3d.createCached(this.x, this.y, this.z);
		vec3d3 = Vec3d.createCached(this.x + this.velocityX, this.y + this.velocityY, this.z + this.velocityZ);
		if (hitResult4 != null) {
			vec3d3 = Vec3d.createCached(hitResult4.pos.x, hitResult4.pos.y, hitResult4.pos.z);
		}

		if (!this.world.isRemote) {
			Object object = null;
			List list = this.world.getEntities(this, this.boundingBox.stretch(this.velocityX, this.velocityY, this.velocityZ).expand(1.0, 1.0, 1.0));
			double d = 0.0;

			for (int n = 0; n < list.size(); n++) {
				Entity entity19 = (Entity)list.get(n);
				if (entity19.isCollidable() && (entity19 != this.owner || this.inAirTime >= 5)) {
					float j20 = 0.3F;
					Box box = entity19.boundingBox.expand(j20, j20, j20);
					HitResult hitResult22 = box.raycast(vec3d2, vec3d3);
					if (hitResult22 != null) {
						double e = vec3d2.distanceTo(hitResult22.pos);
						if (e < d || d == 0.0) {
							object = entity19;
							d = e;
						}
					}
				}
			}

			if (object != null) {
				hitResult4 = new HitResult((Entity)object);
			}
		}

		if (hitResult4 != null) {
			if (hitResult4.entity != null && hitResult4.entity.damage(this.owner, 0)) {
			}

			if (!this.world.isRemote && this.random.nextInt(8) == 0) {
				int j7 = 1;
				if (this.random.nextInt(32) == 0) {
					j7 = 4;
				}

				for (int l = 0; l < j7; l++) {
					ChickenEntity chickenEntity = new ChickenEntity(this.world);
					chickenEntity.setPositionAndAnglesKeepPrevAngles(this.x, this.y, this.z, this.yaw, 0.0F);
					this.world.spawnEntity(chickenEntity);
				}
			}

			for (int k = 0; k < 8; k++) {
				this.world.addParticle("snowballpoof", this.x, this.y, this.z, 0.0, 0.0, 0.0);
			}

			this.markDead();
		}

		this.x = this.x + this.velocityX;
		this.y = this.y + this.velocityY;
		this.z = this.z + this.velocityZ;
		float f = MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
		this.yaw = (float)(Math.atan2(this.velocityX, this.velocityZ) * 180.0 / (float) Math.PI);
		this.pitch = (float)(Math.atan2(this.velocityY, f) * 180.0 / (float) Math.PI);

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
		float g = 0.99F;
		float h = 0.03F;
		if (this.isSubmergedInWater()) {
			for (int m = 0; m < 4; m++) {
				float i18 = 0.25F;
				this.world
					.addParticle(
						"bubble", this.x - this.velocityX * i18, this.y - this.velocityY * i18, this.z - this.velocityZ * i18, this.velocityX, this.velocityY, this.velocityZ
					);
			}

			g = 0.8F;
		}

		this.velocityX *= g;
		this.velocityY *= g;
		this.velocityZ *= g;
		this.velocityY -= h;
		this.setPosition(this.x, this.y, this.z);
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

	@Override
	public void onPlayerInteraction(PlayerEntity player) {
		if (this.inGround && this.owner == player && this.shake <= 0 && player.inventory.addStack(new ItemStack(Item.ARROW, 1))) {
			this.world.playSound(this, "random.pop", 0.2F, ((this.random.nextFloat() - this.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
			player.sendPickup(this, 1);
			this.markDead();
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getShadowRadius() {
		return 0.0F;
	}
}
