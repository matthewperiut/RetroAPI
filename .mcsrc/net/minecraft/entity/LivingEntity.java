package net.minecraft.entity;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public abstract class LivingEntity extends Entity {
	public int maxHealth = 20;
	public float f_26584770;
	public float f_75186175;
	public float bodyYaw = 0.0F;
	public float lastBodyYaw = 0.0F;
	protected float lastWalkProgress;
	protected float walkProgress;
	protected float totalWalkDistance;
	protected float lastTotalWalkDistance;
	protected boolean f_15736313 = true;
	protected String texture = "/mob/char.png";
	protected boolean f_92491955 = true;
	protected float rotationOffset = 0.0F;
	protected String modelName = null;
	protected float f_94758649 = 1.0F;
	protected int scoreAmount = 0;
	protected float damageAmount = 0.0F;
	public boolean interpolateOnly = false;
	public float lastSwingAnimationProgress;
	public float swingAnimationProgress;
	public int health;
	public int lastHealth;
	private int ambientSoundTimer;
	public int hurtTime;
	public int damagedTime;
	public float damagedSwingDir = 0.0F;
	public int deathTime = 0;
	public int attackCooldown = 0;
	public float prevTilt;
	public float tilt;
	protected boolean killedByOtherEntity = false;
	public int f_08869654 = -1;
	public float f_92185951 = (float)(Math.random() * 0.9F + 0.1F);
	public float lastWalkAnimationSpeed;
	public float walkAnimationSpeed;
	public float walkAnimationProgress;
	protected int bodyTrackingIncrements;
	protected double lerpX;
	protected double lerpY;
	protected double lerpZ;
	protected double lerpYaw;
	protected double lerpPitch;
	float f_40453667 = 0.0F;
	protected int prevHealth = 0;
	protected int despawnCounter = 0;
	protected float sidewaysSpeed;
	protected float forwardSpeed;
	protected float rotationSpeed;
	protected boolean jumping = false;
	protected float defaultPitch = 0.0F;
	protected float movementSpeed = 0.7F;
	private Entity lookTarget;
	protected int lookTimer = 0;

	public LivingEntity(World world) {
		super(world);
		this.health = 10;
		this.blocksSameBlockSpawning = true;
		this.f_75186175 = (float)(Math.random() + 1.0) * 0.01F;
		this.setPosition(this.x, this.y, this.z);
		this.f_26584770 = (float)Math.random() * 12398.0F;
		this.yaw = (float)(Math.random() * (float) Math.PI * 2.0);
		this.stepHeight = 0.5F;
	}

	@Override
	protected void initDataTracker() {
	}

	public boolean canSee(Entity entity) {
		return this.world
				.raycast(Vec3d.createCached(this.x, this.y + this.getEyeHeight(), this.z), Vec3d.createCached(entity.x, entity.y + entity.getEyeHeight(), entity.z))
			== null;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public String getTexture() {
		return this.texture;
	}

	@Override
	public boolean isCollidable() {
		return !this.dead;
	}

	@Override
	public boolean isPushable() {
		return !this.dead;
	}

	@Override
	public float getEyeHeight() {
		return this.height * 0.85F;
	}

	public int getMinAmbientSoundDelay() {
		return 80;
	}

	public void makeSound() {
		String string = this.getRandomSound();
		if (string != null) {
			this.world.playSound(this, string, this.getSoundVolume(), (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
		}
	}

	@Override
	public void baseTick() {
		this.lastSwingAnimationProgress = this.swingAnimationProgress;
		super.baseTick();
		if (this.random.nextInt(1000) < this.ambientSoundTimer++) {
			this.ambientSoundTimer = -this.getMinAmbientSoundDelay();
			this.makeSound();
		}

		if (this.isAlive() && this.isInsideWall()) {
			this.damage(null, 1);
		}

		if (this.fireImmune || this.world.isRemote) {
			this.fireTicks = 0;
		}

		if (this.isAlive() && this.isInFluid(Material.WATER) && !this.canBreatheInWater()) {
			this.air--;
			if (this.air == -20) {
				this.air = 0;

				for (int i = 0; i < 8; i++) {
					float f3 = this.random.nextFloat() - this.random.nextFloat();
					float g = this.random.nextFloat() - this.random.nextFloat();
					float h = this.random.nextFloat() - this.random.nextFloat();
					this.world.addParticle("bubble", this.x + f3, this.y + g, this.z + h, this.velocityX, this.velocityY, this.velocityZ);
				}

				this.damage(null, 2);
			}

			this.fireTicks = 0;
		} else {
			this.air = this.maxAir;
		}

		this.prevTilt = this.tilt;
		if (this.attackCooldown > 0) {
			this.attackCooldown--;
		}

		if (this.hurtTime > 0) {
			this.hurtTime--;
		}

		if (this.hearts > 0) {
			this.hearts--;
		}

		if (this.health <= 0) {
			this.deathTime++;
			if (this.deathTime > 20) {
				this.beforeRemove();
				this.markDead();

				for (int j = 0; j < 20; j++) {
					double d = this.random.nextGaussian() * 0.02;
					double e = this.random.nextGaussian() * 0.02;
					double f8 = this.random.nextGaussian() * 0.02;
					this.world
						.addParticle(
							"explode",
							this.x + this.random.nextFloat() * this.width * 2.0F - this.width,
							this.y + this.random.nextFloat() * this.height,
							this.z + this.random.nextFloat() * this.width * 2.0F - this.width,
							d,
							e,
							f8
						);
				}
			}
		}

		this.lastTotalWalkDistance = this.totalWalkDistance;
		this.lastBodyYaw = this.bodyYaw;
		this.prevYaw = this.yaw;
		this.prevPitch = this.pitch;
	}

	public void animateSpawn() {
		for (int i = 0; i < 20; i++) {
			double d = this.random.nextGaussian() * 0.02;
			double e = this.random.nextGaussian() * 0.02;
			double f = this.random.nextGaussian() * 0.02;
			double g = 10.0;
			this.world
				.addParticle(
					"explode",
					this.x + this.random.nextFloat() * this.width * 2.0F - this.width - d * g,
					this.y + this.random.nextFloat() * this.height - e * g,
					this.z + this.random.nextFloat() * this.width * 2.0F - this.width - f * g,
					d,
					e,
					f
				);
		}
	}

	@Override
	public void tickRiding() {
		super.tickRiding();
		this.lastWalkProgress = this.walkProgress;
		this.walkProgress = 0.0F;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setPositionAndAnglesAvoidEntities(double x, double y, double z, float pitch, float yaw, int interpolationSteps) {
		this.standingEyeHeight = 0.0F;
		this.lerpX = x;
		this.lerpY = y;
		this.lerpZ = z;
		this.lerpYaw = pitch;
		this.lerpPitch = yaw;
		this.bodyTrackingIncrements = interpolationSteps;
	}

	@Override
	public void tick() {
		super.tick();
		this.tickMovement();
		double d = this.x - this.prevX;
		double e = this.z - this.prevZ;
		float f = MathHelper.sqrt(d * d + e * e);
		float g = this.bodyYaw;
		float h = 0.0F;
		this.lastWalkProgress = this.walkProgress;
		float i6 = 0.0F;
		if (!(f <= 0.05F)) {
			i6 = 1.0F;
			h = f * 3.0F;
			g = (float)Math.atan2(e, d) * 180.0F / (float) Math.PI - 90.0F;
		}

		if (this.swingAnimationProgress > 0.0F) {
			g = this.yaw;
		}

		if (!this.onGround) {
			i6 = 0.0F;
		}

		this.walkProgress = this.walkProgress + (i6 - this.walkProgress) * 0.3F;
		float j = g - this.bodyYaw;

		while (j < -180.0F) {
			j += 360.0F;
		}

		while (j >= 180.0F) {
			j -= 360.0F;
		}

		this.bodyYaw += j * 0.3F;
		float k = this.yaw - this.bodyYaw;

		while (k < -180.0F) {
			k += 360.0F;
		}

		while (k >= 180.0F) {
			k -= 360.0F;
		}

		int i9 = !(k < -90.0F) && !(k >= 90.0F) ? 0 : 1;
		if (k < -75.0F) {
			k = -75.0F;
		}

		if (k >= 75.0F) {
			k = 75.0F;
		}

		this.bodyYaw = this.yaw - k;
		if (k * k > 2500.0F) {
			this.bodyYaw += k * 0.2F;
		}

		if (i9 != 0) {
			h *= -1.0F;
		}

		while (this.yaw - this.prevYaw < -180.0F) {
			this.prevYaw -= 360.0F;
		}

		while (this.yaw - this.prevYaw >= 180.0F) {
			this.prevYaw += 360.0F;
		}

		while (this.bodyYaw - this.lastBodyYaw < -180.0F) {
			this.lastBodyYaw -= 360.0F;
		}

		while (this.bodyYaw - this.lastBodyYaw >= 180.0F) {
			this.lastBodyYaw += 360.0F;
		}

		while (this.pitch - this.prevPitch < -180.0F) {
			this.prevPitch -= 360.0F;
		}

		while (this.pitch - this.prevPitch >= 180.0F) {
			this.prevPitch += 360.0F;
		}

		this.totalWalkDistance += h;
	}

	@Override
	protected void setBoundingBoxSpacing(float spacingXZ, float spacingY) {
		super.setBoundingBoxSpacing(spacingXZ, spacingY);
	}

	public void heal(int amount) {
		if (this.health > 0) {
			this.health += amount;
			if (this.health > 20) {
				this.health = 20;
			}

			this.hearts = this.maxHealth / 2;
		}
	}

	@Override
	public boolean damage(Entity damageSource, int amount) {
		if (this.world.isRemote) {
			return false;
		}

		this.despawnCounter = 0;
		if (this.health <= 0) {
			return false;
		}

		this.walkAnimationSpeed = 1.5F;
		int i = 1;
		if (this.hearts > this.maxHealth / 2.0F) {
			if (amount <= this.prevHealth) {
				return false;
			}

			this.applyDamage(amount - this.prevHealth);
			this.prevHealth = amount;
			i = 0;
		} else {
			this.prevHealth = amount;
			this.lastHealth = this.health;
			this.hearts = this.maxHealth;
			this.applyDamage(amount);
			this.hurtTime = this.damagedTime = 10;
		}

		this.damagedSwingDir = 0.0F;
		if (i != 0) {
			this.world.broadcastEntityEvent(this, (byte)2);
			this.scheduleVelocityUpdate();
			if (damageSource != null) {
				double d = damageSource.x - this.x;

				double e;
				for (e = damageSource.z - this.z; d * d + e * e < 1.0E-4; e = (Math.random() - Math.random()) * 0.01) {
					d = (Math.random() - Math.random()) * 0.01;
				}

				this.damagedSwingDir = (float)(Math.atan2(e, d) * 180.0 / (float) Math.PI) - this.yaw;
				this.applyKnockback(damageSource, amount, d, e);
			} else {
				this.damagedSwingDir = (int)(Math.random() * 2.0) * 180;
			}
		}

		if (this.health <= 0) {
			if (i != 0) {
				this.world.playSound(this, this.getDeathSound(), this.getSoundVolume(), (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
			}

			this.onKilledBy(damageSource);
		} else if (i != 0) {
			this.world.playSound(this, this.getHurtSound(), this.getSoundVolume(), (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
		}

		return true;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void animateHurt() {
		this.hurtTime = this.damagedTime = 10;
		this.damagedSwingDir = 0.0F;
	}

	protected void applyDamage(int amount) {
		this.health -= amount;
	}

	protected float getSoundVolume() {
		return 1.0F;
	}

	protected String getRandomSound() {
		return null;
	}

	protected String getHurtSound() {
		return "random.hurt";
	}

	protected String getDeathSound() {
		return "random.hurt";
	}

	public void applyKnockback(Entity attacker, int amount, double dx, double dz) {
		float f = MathHelper.sqrt(dx * dx + dz * dz);
		float g = 0.4F;
		this.velocityX /= 2.0;
		this.velocityY /= 2.0;
		this.velocityZ /= 2.0;
		this.velocityX -= dx / f * g;
		this.velocityY += 0.4F;
		this.velocityZ -= dz / f * g;
		if (this.velocityY > 0.4F) {
			this.velocityY = 0.4F;
		}
	}

	public void onKilledBy(Entity adversary) {
		if (this.scoreAmount >= 0 && adversary != null) {
			adversary.updateKilledAchievement(this, this.scoreAmount);
		}

		if (adversary != null) {
			adversary.onKilledOther(this);
		}

		this.killedByOtherEntity = true;
		if (!this.world.isRemote) {
			this.dropItems();
		}

		this.world.broadcastEntityEvent(this, (byte)3);
	}

	protected void dropItems() {
		int i = this.getDroppedItemId();
		if (i > 0) {
			int j = this.random.nextInt(3);

			for (int k = 0; k < j; k++) {
				this.dropItem(i, 1);
			}
		}
	}

	protected int getDroppedItemId() {
		return 0;
	}

	@Override
	protected void onLanding(float fallDistance) {
		super.onLanding(fallDistance);
		int i = (int)Math.ceil(fallDistance - 3.0F);
		if (i > 0) {
			this.damage(null, i);
			int j = this.world.getBlockId(MathHelper.floor(this.x), MathHelper.floor(this.y - 0.2F - this.standingEyeHeight), MathHelper.floor(this.z));
			if (j > 0) {
				BlockSoundGroup blockSoundGroup = Block.BLOCKS[j].soundGroup;
				this.world.playSound(this, blockSoundGroup.getSound(), blockSoundGroup.getVolume() * 0.5F, blockSoundGroup.getPitch() * 0.75F);
			}
		}
	}

	public void travel(float x, float z) {
		if (this.isSubmergedInWater()) {
			double d = this.y;
			this.moveNonSolid(x, z, 0.02F);
			this.move(this.velocityX, this.velocityY, this.velocityZ);
			this.velocityX *= 0.8F;
			this.velocityY *= 0.8F;
			this.velocityZ *= 0.8F;
			this.velocityY -= 0.02;
			if (this.horizontalCollision && this.getEntitiesInside(this.velocityX, this.velocityY + 0.6F - this.y + d, this.velocityZ)) {
				this.velocityY = 0.3F;
			}
		} else if (this.isTouchingLava()) {
			double e = this.y;
			this.moveNonSolid(x, z, 0.02F);
			this.move(this.velocityX, this.velocityY, this.velocityZ);
			this.velocityX *= 0.5;
			this.velocityY *= 0.5;
			this.velocityZ *= 0.5;
			this.velocityY -= 0.02;
			if (this.horizontalCollision && this.getEntitiesInside(this.velocityX, this.velocityY + 0.6F - this.y + e, this.velocityZ)) {
				this.velocityY = 0.3F;
			}
		} else {
			float f5 = 0.91F;
			if (this.onGround) {
				f5 = 0.54600006F;
				int i7 = this.world.getBlockId(MathHelper.floor(this.x), MathHelper.floor(this.boundingBox.minY) - 1, MathHelper.floor(this.z));
				if (i7 > 0) {
					f5 = Block.BLOCKS[i7].slipperiness * 0.91F;
				}
			}

			float g8 = 0.16277136F / (f5 * f5 * f5);
			this.moveNonSolid(x, z, this.onGround ? 0.1F * g8 : 0.02F);
			f5 = 0.91F;
			if (this.onGround) {
				f5 = 0.54600006F;
				int j = this.world.getBlockId(MathHelper.floor(this.x), MathHelper.floor(this.boundingBox.minY) - 1, MathHelper.floor(this.z));
				if (j > 0) {
					f5 = Block.BLOCKS[j].slipperiness * 0.91F;
				}
			}

			if (this.isOnLadder()) {
				float h = 0.15F;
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

				this.fallDistance = 0.0F;
				if (this.velocityY < -0.15) {
					this.velocityY = -0.15;
				}

				if (this.isSneaking() && this.velocityY < 0.0) {
					this.velocityY = 0.0;
				}
			}

			this.move(this.velocityX, this.velocityY, this.velocityZ);
			if (this.horizontalCollision && this.isOnLadder()) {
				this.velocityY = 0.2;
			}

			this.velocityY -= 0.08;
			this.velocityY *= 0.98F;
			this.velocityX *= f5;
			this.velocityZ *= f5;
		}

		this.lastWalkAnimationSpeed = this.walkAnimationSpeed;
		double f6 = this.x - this.prevX;
		double g11 = this.z - this.prevZ;
		float i12 = MathHelper.sqrt(f6 * f6 + g11 * g11) * 4.0F;
		if (i12 > 1.0F) {
			i12 = 1.0F;
		}

		this.walkAnimationSpeed = this.walkAnimationSpeed + (i12 - this.walkAnimationSpeed) * 0.4F;
		this.walkAnimationProgress = this.walkAnimationProgress + this.walkAnimationSpeed;
	}

	public boolean isOnLadder() {
		int i = MathHelper.floor(this.x);
		int j = MathHelper.floor(this.boundingBox.minY);
		int k = MathHelper.floor(this.z);
		return this.world.getBlockId(i, j, k) == Block.LADDER.id;
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		nbt.putShort("Health", (short)this.health);
		nbt.putShort("HurtTime", (short)this.hurtTime);
		nbt.putShort("DeathTime", (short)this.deathTime);
		nbt.putShort("AttackTime", (short)this.attackCooldown);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		this.health = nbt.getShort("Health");
		if (!nbt.contains("Health")) {
			this.health = 10;
		}

		this.hurtTime = nbt.getShort("HurtTime");
		this.deathTime = nbt.getShort("DeathTime");
		this.attackCooldown = nbt.getShort("AttackTime");
	}

	@Override
	public boolean isAlive() {
		return !this.dead && this.health > 0;
	}

	public boolean canBreatheInWater() {
		return false;
	}

	public void tickMovement() {
		if (this.bodyTrackingIncrements > 0) {
			double d = this.x + (this.lerpX - this.x) / this.bodyTrackingIncrements;
			double e = this.y + (this.lerpY - this.y) / this.bodyTrackingIncrements;
			double f = this.z + (this.lerpZ - this.z) / this.bodyTrackingIncrements;
			double g = this.lerpYaw - this.yaw;

			while (g < -180.0) {
				g += 360.0;
			}

			while (g >= 180.0) {
				g -= 360.0;
			}

			this.yaw = (float)(this.yaw + g / this.bodyTrackingIncrements);
			this.pitch = (float)(this.pitch + (this.lerpPitch - this.pitch) / this.bodyTrackingIncrements);
			this.bodyTrackingIncrements--;
			this.setPosition(d, e, f);
			this.setRotation(this.yaw, this.pitch);
			List list10 = this.world.getEntityCollisions(this, this.boundingBox.contract(0.03125, 0.0, 0.03125));
			if (list10.size() > 0) {
				double h = 0.0;

				for (int l = 0; l < list10.size(); l++) {
					Box box = (Box)list10.get(l);
					if (box.maxY > h) {
						h = box.maxY;
					}
				}

				e += h - this.boundingBox.minY;
				this.setPosition(d, e, f);
			}
		}

		if (this.isImmobile()) {
			this.jumping = false;
			this.sidewaysSpeed = 0.0F;
			this.forwardSpeed = 0.0F;
			this.rotationSpeed = 0.0F;
		} else if (!this.interpolateOnly) {
			this.tickLiving();
		}

		int i = this.isSubmergedInWater();
		int j = this.isTouchingLava();
		if (this.jumping) {
			if (i != 0) {
				this.velocityY += 0.04F;
			} else if (j != 0) {
				this.velocityY += 0.04F;
			} else if (this.onGround) {
				this.jump();
			}
		}

		this.sidewaysSpeed *= 0.98F;
		this.forwardSpeed *= 0.98F;
		this.rotationSpeed *= 0.9F;
		this.travel(this.sidewaysSpeed, this.forwardSpeed);
		List list5 = this.world.getEntities(this, this.boundingBox.expand(0.2F, 0.0, 0.2F));
		if (list5 != null && list5.size() > 0) {
			for (int k = 0; k < list5.size(); k++) {
				Entity entity = (Entity)list5.get(k);
				if (entity.isPushable()) {
					entity.onCollision(this);
				}
			}
		}
	}

	protected boolean isImmobile() {
		return this.health <= 0;
	}

	protected void jump() {
		this.velocityY = 0.42F;
	}

	protected boolean canDespawn() {
		return true;
	}

	protected void tryDespawn() {
		PlayerEntity playerEntity = this.world.getClosestPlayer(this, -1.0);
		if (this.canDespawn() && playerEntity != null) {
			double d = playerEntity.x - this.x;
			double e = playerEntity.y - this.y;
			double f = playerEntity.z - this.z;
			double g = d * d + e * e + f * f;
			if (g > 16384.0) {
				this.markDead();
			}

			if (this.despawnCounter > 600 && this.random.nextInt(800) == 0) {
				if (g < 1024.0) {
					this.despawnCounter = 0;
				} else {
					this.markDead();
				}
			}
		}
	}

	protected void tickLiving() {
		this.despawnCounter++;
		PlayerEntity playerEntity = this.world.getClosestPlayer(this, -1.0);
		this.tryDespawn();
		this.sidewaysSpeed = 0.0F;
		this.forwardSpeed = 0.0F;
		float f = 8.0F;
		if (this.random.nextFloat() < 0.02F) {
			playerEntity = this.world.getClosestPlayer(this, f);
			if (playerEntity != null) {
				this.lookTarget = playerEntity;
				this.lookTimer = 10 + this.random.nextInt(20);
			} else {
				this.rotationSpeed = (this.random.nextFloat() - 0.5F) * 20.0F;
			}
		}

		if (this.lookTarget != null) {
			this.lookAt(this.lookTarget, 10.0F, this.getMaxLookPitchChange());
			if (this.lookTimer-- <= 0 || this.lookTarget.dead || this.lookTarget.getSquaredDistance(this) > f * f) {
				this.lookTarget = null;
			}
		} else {
			if (this.random.nextFloat() < 0.05F) {
				this.rotationSpeed = (this.random.nextFloat() - 0.5F) * 20.0F;
			}

			this.yaw = this.yaw + this.rotationSpeed;
			this.pitch = this.defaultPitch;
		}

		int i = this.isSubmergedInWater();
		int j = this.isTouchingLava();
		if (i != 0 || j != 0) {
			this.jumping = this.random.nextFloat() < 0.8F;
		}
	}

	protected int getMaxLookPitchChange() {
		return 40;
	}

	public void lookAt(Entity target, float maxPitch, float maxYaw) {
		double d = target.x - this.x;
		double g7 = target.z - this.z;
		double e;
		if (target instanceof LivingEntity) {
			LivingEntity livingEntity = (LivingEntity)target;
			e = this.y + this.getEyeHeight() - (livingEntity.y + livingEntity.getEyeHeight());
		} else {
			e = (target.boundingBox.minY + target.boundingBox.maxY) / 2.0 - (this.y + this.getEyeHeight());
		}

		double h = MathHelper.sqrt(d * d + g7 * g7);
		float f10 = (float)(Math.atan2(g7, d) * 180.0 / (float) Math.PI) - 90.0F;
		float g11 = (float)(-(Math.atan2(e, h) * 180.0 / (float) Math.PI));
		this.pitch = -this.lerpRotation(this.pitch, g11, maxYaw);
		this.yaw = this.lerpRotation(this.yaw, f10, maxPitch);
	}

	public boolean hasLookTarget() {
		return this.lookTarget != null;
	}

	public Entity getLookTarget() {
		return this.lookTarget;
	}

	private float lerpRotation(float from, float to, float maxChange) {
		float f = to - from;

		while (f < -180.0F) {
			f += 360.0F;
		}

		while (f >= 180.0F) {
			f -= 360.0F;
		}

		if (f > maxChange) {
			f = maxChange;
		}

		if (f < -maxChange) {
			f = -maxChange;
		}

		return from + f;
	}

	public void beforeRemove() {
	}

	public boolean canSpawn() {
		return this.world.canSpawnEntity(this.boundingBox)
			&& this.world.getEntityCollisions(this, this.boundingBox).size() == 0
			&& !this.world.isBoxSubmergedInFluid(this.boundingBox);
	}

	@Override
	protected void tickInVoid() {
		this.damage(null, 4);
	}

	@Environment(EnvType.CLIENT)
	public float getHandSwingProgress(float f) {
		float f2 = this.swingAnimationProgress - this.lastSwingAnimationProgress;
		if (f2 < 0.0F) {
			f2++;
		}

		return this.lastSwingAnimationProgress + f2 * f;
	}

	@Environment(EnvType.CLIENT)
	public Vec3d getPosition(float tickDelta) {
		if (tickDelta == 1.0F) {
			return Vec3d.createCached(this.x, this.y, this.z);
		}

		double d = this.prevX + (this.x - this.prevX) * tickDelta;
		double e = this.prevY + (this.y - this.prevY) * tickDelta;
		double f = this.prevZ + (this.z - this.prevZ) * tickDelta;
		return Vec3d.createCached(d, e, f);
	}

	@Override
	public Vec3d getLookVector() {
		return this.getLookVector(1.0F);
	}

	public Vec3d getLookVector(float tickDelta) {
		if (tickDelta == 1.0F) {
			float f = MathHelper.cos(-this.yaw * (float) (Math.PI / 180.0) - (float) Math.PI);
			float h = MathHelper.sin(-this.yaw * (float) (Math.PI / 180.0) - (float) Math.PI);
			float j = -MathHelper.cos(-this.pitch * (float) (Math.PI / 180.0));
			float l = MathHelper.sin(-this.pitch * (float) (Math.PI / 180.0));
			return Vec3d.createCached(h * j, l, f * j);
		} else {
			float g = this.prevPitch + (this.pitch - this.prevPitch) * tickDelta;
			float i = this.prevYaw + (this.yaw - this.prevYaw) * tickDelta;
			float k = MathHelper.cos(-i * (float) (Math.PI / 180.0) - (float) Math.PI);
			float m = MathHelper.sin(-i * (float) (Math.PI / 180.0) - (float) Math.PI);
			float n = -MathHelper.cos(-g * (float) (Math.PI / 180.0));
			float o = MathHelper.sin(-g * (float) (Math.PI / 180.0));
			return Vec3d.createCached(m * n, o, k * n);
		}
	}

	@Environment(EnvType.CLIENT)
	public HitResult raycast(double distance, float tickDelta) {
		Vec3d vec3d3 = this.getPosition(tickDelta);
		Vec3d vec3d4 = this.getLookVector(tickDelta);
		Vec3d vec3d5 = vec3d3.add(vec3d4.x * distance, vec3d4.y * distance, vec3d4.z * distance);
		return this.world.raycast(vec3d3, vec3d5);
	}

	public int getLimitPerChunk() {
		return 4;
	}

	@Environment(EnvType.CLIENT)
	public ItemStack getHeldItem() {
		return null;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void processServerEntityStatus(byte status) {
		if (status == 2) {
			this.walkAnimationSpeed = 1.5F;
			this.hearts = this.maxHealth;
			this.hurtTime = this.damagedTime = 10;
			this.damagedSwingDir = 0.0F;
			this.world.playSound(this, this.getHurtSound(), this.getSoundVolume(), (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
			this.damage(null, 0);
		} else if (status == 3) {
			this.world.playSound(this, this.getDeathSound(), this.getSoundVolume(), (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
			this.health = 0;
			this.onKilledBy(null);
		} else {
			super.processServerEntityStatus((byte)status);
		}
	}

	public boolean isSleeping() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	public int getItemStackTextureId(ItemStack stack) {
		return stack.getTextureId();
	}
}
