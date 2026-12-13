package net.minecraft.entity.projectile;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class FireballEntity extends Entity {
	private int blockX = -1;
	private int blockY = -1;
	private int blockZ = -1;
	private int blockId = 0;
	private boolean inGround = false;
	public int shake = 0;
	public LivingEntity owner;
	private int removalTimer;
	private int inAirTime = 0;
	public double powerX;
	public double powerY;
	public double powerZ;

	public FireballEntity(World world) {
		super(world);
		this.setBoundingBoxSpacing(1.0F, 1.0F);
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

	@Environment(EnvType.CLIENT)
	public FireballEntity(World world, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
		super(world);
		this.setBoundingBoxSpacing(1.0F, 1.0F);
		this.setPositionAndAnglesKeepPrevAngles(x, y, z, this.yaw, this.pitch);
		this.setPosition(x, y, z);
		double d = MathHelper.sqrt(velocityX * velocityX + velocityY * velocityY + velocityZ * velocityZ);
		this.powerX = velocityX / d * 0.1;
		this.powerY = velocityY / d * 0.1;
		this.powerZ = velocityZ / d * 0.1;
	}

	public FireballEntity(World world, LivingEntity owner, double velocityX, double velocityY, double velocityZ) {
		super(world);
		this.owner = owner;
		this.setBoundingBoxSpacing(1.0F, 1.0F);
		this.setPositionAndAnglesKeepPrevAngles(owner.x, owner.y, owner.z, owner.yaw, owner.pitch);
		this.setPosition(this.x, this.y, this.z);
		this.standingEyeHeight = 0.0F;
		this.velocityX = this.velocityY = this.velocityZ = 0.0;
		velocityX += this.random.nextGaussian() * 0.4;
		velocityY += this.random.nextGaussian() * 0.4;
		velocityZ += this.random.nextGaussian() * 0.4;
		double d = MathHelper.sqrt(velocityX * velocityX + velocityY * velocityY + velocityZ * velocityZ);
		this.powerX = velocityX / d * 0.1;
		this.powerY = velocityY / d * 0.1;
		this.powerZ = velocityZ / d * 0.1;
	}

	@Override
	public void tick() {
		super.tick();
		this.fireTicks = 10;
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

		Object object = null;
		List list = this.world.getEntities(this, this.boundingBox.stretch(this.velocityX, this.velocityY, this.velocityZ).expand(1.0, 1.0, 1.0));
		double d = 0.0;

		for (int j = 0; j < list.size(); j++) {
			Entity entity11 = (Entity)list.get(j);
			if (entity11.isCollidable() && (entity11 != this.owner || this.inAirTime >= 25)) {
				float h = 0.3F;
				Box box = entity11.boundingBox.expand(h, h, h);
				HitResult hitResult17 = box.raycast(vec3d2, vec3d3);
				if (hitResult17 != null) {
					double e = vec3d2.distanceTo(hitResult17.pos);
					if (e < d || d == 0.0) {
						object = entity11;
						d = e;
					}
				}
			}
		}

		if (object != null) {
			hitResult4 = new HitResult((Entity)object);
		}

		if (hitResult4 != null) {
			if (!this.world.isRemote) {
				if (hitResult4.entity != null && hitResult4.entity.damage(this.owner, 0)) {
				}

				this.world.createExplosion(null, this.x, this.y, this.z, 1.0F, true);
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
		float g = 0.95F;
		if (this.isSubmergedInWater()) {
			for (int k = 0; k < 4; k++) {
				float i16 = 0.25F;
				this.world
					.addParticle(
						"bubble", this.x - this.velocityX * i16, this.y - this.velocityY * i16, this.z - this.velocityZ * i16, this.velocityX, this.velocityY, this.velocityZ
					);
			}

			g = 0.8F;
		}

		this.velocityX = this.velocityX + this.powerX;
		this.velocityY = this.velocityY + this.powerY;
		this.velocityZ = this.velocityZ + this.powerZ;
		this.velocityX *= g;
		this.velocityY *= g;
		this.velocityZ *= g;
		this.world.addParticle("smoke", this.x, this.y + 0.5, this.z, 0.0, 0.0, 0.0);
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
	public boolean isCollidable() {
		return true;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getTargetingMargin() {
		return 1.0F;
	}

	@Override
	public boolean damage(Entity damageSource, int amount) {
		this.scheduleVelocityUpdate();
		if (damageSource != null) {
			Vec3d vec3d = damageSource.getLookVector();
			if (vec3d != null) {
				this.velocityX = vec3d.x;
				this.velocityY = vec3d.y;
				this.velocityZ = vec3d.z;
				this.powerX = this.velocityX * 0.1;
				this.powerY = this.velocityY * 0.1;
				this.powerZ = this.velocityZ * 0.1;
			}

			return true;
		} else {
			return false;
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getShadowRadius() {
		return 0.0F;
	}
}
