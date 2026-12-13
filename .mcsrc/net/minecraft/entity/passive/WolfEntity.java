package net.minecraft.entity.passive;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.FoodItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class WolfEntity extends AnimalEntity {
	private boolean begging = false;
	private float begAnimationProgress;
	private float lastBegAnimationProcess;
	private boolean furWet;
	private boolean shakingWaterOff;
	private float shakeProgress;
	private float lastShakeProgress;

	public WolfEntity(World world) {
		super(world);
		this.texture = "/mob/wolf.png";
		this.setBoundingBoxSpacing(0.8F, 0.8F);
		this.movementSpeed = 1.1F;
		this.health = 8;
	}

	@Override
	protected void initDataTracker() {
		super.initDataTracker();
		this.dataTracker.startTracking(16, (byte)0);
		this.dataTracker.startTracking(17, "");
		this.dataTracker.startTracking(18, new Integer(this.health));
	}

	@Override
	protected boolean bypassesSteppingEffects() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public String getTexture() {
		if (this.isTamed()) {
			return "/mob/wolf_tame.png";
		} else {
			return this.isAngry() ? "/mob/wolf_angry.png" : super.getTexture();
		}
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		nbt.putBoolean("Angry", this.isAngry());
		nbt.putBoolean("Sitting", this.isInSittingPose());
		if (this.getOwnerName() == null) {
			nbt.putString("Owner", "");
		} else {
			nbt.putString("Owner", this.getOwnerName());
		}
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		this.setAngry(nbt.getBoolean("Angry"));
		this.setSitting(nbt.getBoolean("Sitting"));
		String string = nbt.getString("Owner");
		if (string.length() > 0) {
			this.setOwnerName(string);
			this.setTamed(true);
		}
	}

	@Override
	protected boolean canDespawn() {
		return !this.isTamed();
	}

	@Override
	protected String getRandomSound() {
		if (this.isAngry()) {
			return "mob.wolf.growl";
		} else if (this.random.nextInt(3) == 0) {
			return this.isTamed() && this.dataTracker.getInt(18) < 10 ? "mob.wolf.whine" : "mob.wolf.panting";
		} else {
			return "mob.wolf.bark";
		}
	}

	@Override
	protected String getHurtSound() {
		return "mob.wolf.hurt";
	}

	@Override
	protected String getDeathSound() {
		return "mob.wolf.death";
	}

	@Override
	protected float getSoundVolume() {
		return 0.4F;
	}

	@Override
	protected int getDroppedItemId() {
		return -1;
	}

	@Override
	protected void tickLiving() {
		super.tickLiving();
		if (!this.movementBlocked && !this.hasPath() && this.isTamed() && this.vehicle == null) {
			PlayerEntity playerEntity = this.world.getPlayer(this.getOwnerName());
			if (playerEntity != null) {
				float f = playerEntity.getDistance(this);
				if (f > 5.0F) {
					this.damage(playerEntity, f);
				}
			} else if (!this.isSubmergedInWater()) {
				this.setSitting(true);
			}
		} else if (this.target == null && !this.hasPath() && !this.isTamed() && this.world.random.nextInt(100) == 0) {
			List list = this.world
				.collectEntitiesByClass(SheepEntity.class, Box.createCached(this.x, this.y, this.z, this.x + 1.0, this.y + 1.0, this.z + 1.0).expand(16.0, 4.0, 16.0));
			if (!list.isEmpty()) {
				this.setTarget((Entity)list.get(this.world.random.nextInt(list.size())));
			}
		}

		if (this.isSubmergedInWater()) {
			this.setSitting(false);
		}

		if (!this.world.isRemote) {
			this.dataTracker.set(18, this.health);
		}
	}

	@Override
	public void tickMovement() {
		super.tickMovement();
		this.begging = false;
		if (this.hasLookTarget() && !this.hasPath() && !this.isAngry()) {
			Entity entity = this.getLookTarget();
			if (entity instanceof PlayerEntity) {
				PlayerEntity playerEntity = (PlayerEntity)entity;
				ItemStack itemStack = playerEntity.inventory.getSelectedItem();
				if (itemStack != null) {
					if (!this.isTamed() && itemStack.itemId == Item.BONE.id) {
						this.begging = true;
					} else if (this.isTamed() && Item.ITEMS[itemStack.itemId] instanceof FoodItem) {
						this.begging = ((FoodItem)Item.ITEMS[itemStack.itemId]).isMeat();
					}
				}
			}
		}

		if (!this.interpolateOnly && this.furWet && !this.shakingWaterOff && !this.hasPath() && this.onGround) {
			this.shakingWaterOff = true;
			this.shakeProgress = 0.0F;
			this.lastShakeProgress = 0.0F;
			this.world.broadcastEntityEvent(this, (byte)8);
		}
	}

	@Override
	public void tick() {
		super.tick();
		this.lastBegAnimationProcess = this.begAnimationProgress;
		if (this.begging) {
			this.begAnimationProgress = this.begAnimationProgress + (1.0F - this.begAnimationProgress) * 0.4F;
		} else {
			this.begAnimationProgress = this.begAnimationProgress + (0.0F - this.begAnimationProgress) * 0.4F;
		}

		if (this.begging) {
			this.lookTimer = 10;
		}

		if (this.isWet()) {
			this.furWet = true;
			this.shakingWaterOff = false;
			this.shakeProgress = 0.0F;
			this.lastShakeProgress = 0.0F;
		} else if ((this.furWet || this.shakingWaterOff) && this.shakingWaterOff) {
			if (this.shakeProgress == 0.0F) {
				this.world.playSound(this, "mob.wolf.shake", this.getSoundVolume(), (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
			}

			this.lastShakeProgress = this.shakeProgress;
			this.shakeProgress += 0.05F;
			if (this.lastShakeProgress >= 2.0F) {
				this.furWet = false;
				this.shakingWaterOff = false;
				this.lastShakeProgress = 0.0F;
				this.shakeProgress = 0.0F;
			}

			if (this.shakeProgress > 0.4F) {
				float f = (float)this.boundingBox.minY;
				int i = (int)(MathHelper.sin((this.shakeProgress - 0.4F) * (float) Math.PI) * 7.0F);

				for (int j = 0; j < i; j++) {
					float g = (this.random.nextFloat() * 2.0F - 1.0F) * this.width * 0.5F;
					float h = (this.random.nextFloat() * 2.0F - 1.0F) * this.width * 0.5F;
					this.world.addParticle("splash", this.x + g, f + 0.8F, this.z + h, this.velocityX, this.velocityY, this.velocityZ);
				}
			}
		}
	}

	@Environment(EnvType.CLIENT)
	public boolean isFurWet() {
		return this.furWet;
	}

	@Environment(EnvType.CLIENT)
	public float getFurBrightnessMultiplier(float tickDelta) {
		return 0.75F + (this.lastShakeProgress + (this.shakeProgress - this.lastShakeProgress) * tickDelta) / 2.0F * 0.25F;
	}

	@Environment(EnvType.CLIENT)
	public float getShakeAnimationProgress(float tickDelta, float offset) {
		float f = (this.lastShakeProgress + (this.shakeProgress - this.lastShakeProgress) * tickDelta + offset) / 1.8F;
		if (f < 0.0F) {
			f = 0.0F;
		} else if (f > 1.0F) {
			f = 1.0F;
		}

		return MathHelper.sin(f * (float) Math.PI) * MathHelper.sin(f * (float) Math.PI * 11.0F) * 0.15F * (float) Math.PI;
	}

	@Environment(EnvType.CLIENT)
	public float getBegAnimationProgress(float tickDelta) {
		return (this.lastBegAnimationProcess + (this.begAnimationProgress - this.lastBegAnimationProcess) * tickDelta) * 0.15F * (float) Math.PI;
	}

	@Override
	public float getEyeHeight() {
		return this.height * 0.8F;
	}

	@Override
	protected int getMaxLookPitchChange() {
		return this.isInSittingPose() ? 20 : super.getMaxLookPitchChange();
	}

	private void damage(Entity source, float amount) {
		Path path = this.world.findPath(this, source, 16.0F);
		if (path == null && amount > 12.0F) {
			int i = MathHelper.floor(source.x) - 2;
			int j = MathHelper.floor(source.z) - 2;
			int k = MathHelper.floor(source.boundingBox.minY);

			for (int l = 0; l <= 4; l++) {
				for (int m = 0; m <= 4; m++) {
					if ((l < 1 || m < 1 || l > 3 || m > 3)
						&& this.world.shouldSuffocate(i + l, k - 1, j + m)
						&& !this.world.shouldSuffocate(i + l, k, j + m)
						&& !this.world.shouldSuffocate(i + l, k + 1, j + m)) {
						this.setPositionAndAnglesKeepPrevAngles(i + l + 0.5F, k, j + m + 0.5F, this.yaw, this.pitch);
						return;
					}
				}
			}
		} else {
			this.setPath(path);
		}
	}

	@Override
	protected boolean isMovementBlocked() {
		return this.isInSittingPose() || this.shakingWaterOff;
	}

	@Override
	public boolean damage(Entity damageSource, int amount) {
		this.setSitting(false);
		if (damageSource != null && !(damageSource instanceof PlayerEntity) && !(damageSource instanceof ArrowEntity)) {
			amount = (amount + 1) / 2;
		}

		if (!super.damage(damageSource, amount)) {
			return false;
		}

		if (!this.isTamed() && !this.isAngry()) {
			if (damageSource instanceof PlayerEntity) {
				this.setAngry(true);
				this.target = damageSource;
			}

			if (damageSource instanceof ArrowEntity && ((ArrowEntity)damageSource).owner != null) {
				damageSource = ((ArrowEntity)damageSource).owner;
			}

			if (damageSource instanceof LivingEntity) {
				for (Entity entity : this.world
					.collectEntitiesByClass(WolfEntity.class, Box.createCached(this.x, this.y, this.z, this.x + 1.0, this.y + 1.0, this.z + 1.0).expand(16.0, 4.0, 16.0))) {
					WolfEntity wolfEntity = (WolfEntity)entity;
					if (!wolfEntity.isTamed() && wolfEntity.target == null) {
						wolfEntity.target = damageSource;
						if (damageSource instanceof PlayerEntity) {
							wolfEntity.setAngry(true);
						}
					}
				}
			}
		} else if (damageSource != this && damageSource != null) {
			if (this.isTamed() && damageSource instanceof PlayerEntity && ((PlayerEntity)damageSource).name.equalsIgnoreCase(this.getOwnerName())) {
				return true;
			}

			this.target = damageSource;
		}

		return true;
	}

	@Override
	protected Entity getTargetInRange() {
		return this.isAngry() ? this.world.getClosestPlayer(this, 16.0) : null;
	}

	@Override
	protected void attack(Entity other, float distance) {
		if (!(distance > 2.0F) || !(distance < 6.0F) || this.random.nextInt(10) != 0) {
			if (distance < 1.5 && other.boundingBox.maxY > this.boundingBox.minY && other.boundingBox.minY < this.boundingBox.maxY) {
				this.attackCooldown = 20;
				int i = 2;
				if (this.isTamed()) {
					i = 4;
				}

				other.damage(this, i);
			}
		} else if (this.onGround) {
			double d = other.x - this.x;
			double e = other.z - this.z;
			float f = MathHelper.sqrt(d * d + e * e);
			this.velocityX = d / f * 0.5 * 0.8F + this.velocityX * 0.2F;
			this.velocityZ = e / f * 0.5 * 0.8F + this.velocityZ * 0.2F;
			this.velocityY = 0.4F;
		}
	}

	@Override
	public boolean interact(PlayerEntity player) {
		ItemStack itemStack = player.inventory.getSelectedItem();
		if (!this.isTamed()) {
			if (itemStack != null && itemStack.itemId == Item.BONE.id && !this.isAngry()) {
				itemStack.count--;
				if (itemStack.count <= 0) {
					player.inventory.setStack(player.inventory.selectedSlot, null);
				}

				if (!this.world.isRemote) {
					if (this.random.nextInt(3) == 0) {
						this.setTamed(true);
						this.setPath(null);
						this.setSitting(true);
						this.health = 20;
						this.setOwnerName(player.name);
						this.showFeedParticles(true);
						this.world.broadcastEntityEvent(this, (byte)7);
					} else {
						this.showFeedParticles(false);
						this.world.broadcastEntityEvent(this, (byte)6);
					}
				}

				return true;
			}
		} else {
			if (itemStack != null && Item.ITEMS[itemStack.itemId] instanceof FoodItem) {
				FoodItem foodItem = (FoodItem)Item.ITEMS[itemStack.itemId];
				if (foodItem.isMeat() && this.dataTracker.getInt(18) < 20) {
					itemStack.count--;
					if (itemStack.count <= 0) {
						player.inventory.setStack(player.inventory.selectedSlot, null);
					}

					this.heal(((FoodItem)Item.RAW_PORKCHOP).getHealthRestored());
					return true;
				}
			}

			if (player.name.equalsIgnoreCase(this.getOwnerName())) {
				if (!this.world.isRemote) {
					this.setSitting(!this.isInSittingPose());
					this.jumping = false;
					this.setPath(null);
				}

				return true;
			}
		}

		return false;
	}

	void showFeedParticles(boolean hearts) {
		String string = "heart";
		if (!hearts) {
			string = "smoke";
		}

		for (int i = 0; i < 7; i++) {
			double d = this.random.nextGaussian() * 0.02;
			double e = this.random.nextGaussian() * 0.02;
			double f = this.random.nextGaussian() * 0.02;
			this.world
				.addParticle(
					string,
					this.x + this.random.nextFloat() * this.width * 2.0F - this.width,
					this.y + 0.5 + this.random.nextFloat() * this.height,
					this.z + this.random.nextFloat() * this.width * 2.0F - this.width,
					d,
					e,
					f
				);
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void processServerEntityStatus(byte status) {
		if (status == 7) {
			this.showFeedParticles(true);
		} else if (status == 6) {
			this.showFeedParticles(false);
		} else if (status == 8) {
			this.shakingWaterOff = true;
			this.shakeProgress = 0.0F;
			this.lastShakeProgress = 0.0F;
		} else {
			super.processServerEntityStatus((byte)status);
		}
	}

	@Environment(EnvType.CLIENT)
	public float getTailAngle() {
		if (this.isAngry()) {
			return 1.5393804F;
		} else {
			return this.isTamed() ? (0.55F - (20 - this.dataTracker.getInt(18)) * 0.02F) * (float) Math.PI : (float) (Math.PI / 5);
		}
	}

	@Override
	public int getLimitPerChunk() {
		return 8;
	}

	public String getOwnerName() {
		return this.dataTracker.getString(17);
	}

	public void setOwnerName(String owner) {
		this.dataTracker.set(17, owner);
	}

	public boolean isInSittingPose() {
		return (this.dataTracker.getByte(16) & 1) != 0;
	}

	public void setSitting(boolean inSittingPose) {
		int i = this.dataTracker.getByte(16);
		if (inSittingPose) {
			this.dataTracker.set(16, (byte)(i | 1));
		} else {
			this.dataTracker.set(16, (byte)(i & -2));
		}
	}

	public boolean isAngry() {
		return (this.dataTracker.getByte(16) & 2) != 0;
	}

	public void setAngry(boolean angry) {
		int i = this.dataTracker.getByte(16);
		if (angry) {
			this.dataTracker.set(16, (byte)(i | 2));
		} else {
			this.dataTracker.set(16, (byte)(i & -3));
		}
	}

	public boolean isTamed() {
		return (this.dataTracker.getByte(16) & 4) != 0;
	}

	public void setTamed(boolean tamed) {
		int i = this.dataTracker.getByte(16);
		if (tamed) {
			this.dataTracker.set(16, (byte)(i | 4));
		} else {
			this.dataTracker.set(16, (byte)(i & -5));
		}
	}
}
