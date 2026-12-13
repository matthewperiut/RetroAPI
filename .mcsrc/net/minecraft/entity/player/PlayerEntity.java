package net.minecraft.entity.player;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.achievement.Achievements;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.MonsterEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.stat.Stat;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSource;

public abstract class PlayerEntity extends LivingEntity {
	public PlayerInventory inventory = new PlayerInventory(this);
	public ScreenHandler playerScreenHandler;
	public ScreenHandler currentScreenHandler;
	public byte unused = 0;
	public int score = 0;
	public float prevStepBobbingAmount;
	public float stepBobbingAmount;
	public boolean handSwinging = false;
	public int handSwingTicks = 0;
	public String name;
	public int dimensionId;
	@Environment(EnvType.CLIENT)
	public String playerCapeUrl;
	public double prevCapeX;
	public double prevCapeY;
	public double prevCapeZ;
	public double capeX;
	public double capeY;
	public double capeZ;
	protected boolean sleeping;
	public Vec3i sleepingPos;
	private int sleepTimer;
	public float sleepOffsetX;
	@Environment(EnvType.CLIENT)
	public float sleepOffsetY;
	public float sleepOffsetZ;
	private Vec3i spawnPos;
	private Vec3i ridingStartPos;
	public int portalCooldown = 20;
	protected boolean inTeleportationState = false;
	public float changeDimensionCooldown;
	@Environment(EnvType.CLIENT)
	public float lastScreenDistortion;
	private int damageSpill = 0;
	public FishingBobberEntity fishHook = null;

	public PlayerEntity(World world) {
		super(world);
		this.playerScreenHandler = new PlayerScreenHandler(this.inventory, !world.isRemote);
		this.currentScreenHandler = this.playerScreenHandler;
		this.standingEyeHeight = 1.62F;
		Vec3i vec3i = world.getSpawnPos();
		this.setPositionAndAnglesKeepPrevAngles(vec3i.x + 0.5, vec3i.y + 1, vec3i.z + 0.5, 0.0F, 0.0F);
		this.health = 20;
		this.modelName = "humanoid";
		this.rotationOffset = 180.0F;
		this.fireImmunityTicks = 20;
		this.texture = "/mob/char.png";
	}

	@Override
	protected void initDataTracker() {
		super.initDataTracker();
		this.dataTracker.startTracking(16, (byte)0);
	}

	@Override
	public void tick() {
		if (this.isSleeping()) {
			this.sleepTimer++;
			if (this.sleepTimer > 100) {
				this.sleepTimer = 100;
			}

			if (!this.world.isRemote) {
				if (!this.isSleepingInBed()) {
					this.wakeUp(true, true, false);
				} else if (this.world.canMonsterSpawn()) {
					this.wakeUp(false, true, true);
				}
			}
		} else if (this.sleepTimer > 0) {
			this.sleepTimer++;
			if (this.sleepTimer >= 110) {
				this.sleepTimer = 0;
			}
		}

		super.tick();
		if (!this.world.isRemote && this.currentScreenHandler != null && !this.currentScreenHandler.canUse(this)) {
			this.closeHandledScreen();
			this.currentScreenHandler = this.playerScreenHandler;
		}

		this.prevCapeX = this.capeX;
		this.prevCapeY = this.capeY;
		this.prevCapeZ = this.capeZ;
		double d = this.x - this.capeX;
		double e = this.y - this.capeY;
		double f = this.z - this.capeZ;
		double g = 10.0;
		if (d > g) {
			this.prevCapeX = this.capeX = this.x;
		}

		if (f > g) {
			this.prevCapeZ = this.capeZ = this.z;
		}

		if (e > g) {
			this.prevCapeY = this.capeY = this.y;
		}

		if (d < -g) {
			this.prevCapeX = this.capeX = this.x;
		}

		if (f < -g) {
			this.prevCapeZ = this.capeZ = this.z;
		}

		if (e < -g) {
			this.prevCapeY = this.capeY = this.y;
		}

		this.capeX += d * 0.25;
		this.capeZ += f * 0.25;
		this.capeY += e * 0.25;
		this.increaseStat(Stats.PLAY_ONE_MINUTE, 1);
		if (this.vehicle == null) {
			this.ridingStartPos = null;
		}
	}

	@Override
	protected boolean isImmobile() {
		return this.health <= 0 || this.isSleeping();
	}

	protected void closeHandledScreen() {
		this.currentScreenHandler = this.playerScreenHandler;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void updateCapeUrl() {
		this.playerCapeUrl = "http://s3.amazonaws.com/MinecraftCloaks/" + this.name + ".png";
		this.capeUrl = this.playerCapeUrl;
	}

	@Override
	public void tickRiding() {
		double d = this.x;
		double e = this.y;
		double f = this.z;
		super.tickRiding();
		this.prevStepBobbingAmount = this.stepBobbingAmount;
		this.stepBobbingAmount = 0.0F;
		this.increaseRidingMotionStats(this.x - d, this.y - e, this.z - f);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void teleportTop() {
		this.standingEyeHeight = 1.62F;
		this.setBoundingBoxSpacing(0.6F, 1.8F);
		super.teleportTop();
		this.health = 20;
		this.deathTime = 0;
	}

	@Override
	protected void tickLiving() {
		if (this.handSwinging) {
			this.handSwingTicks++;
			if (this.handSwingTicks >= 8) {
				this.handSwingTicks = 0;
				this.handSwinging = false;
			}
		} else {
			this.handSwingTicks = 0;
		}

		this.swingAnimationProgress = this.handSwingTicks / 8.0F;
	}

	@Override
	public void tickMovement() {
		if (this.world.difficulty == 0 && this.health < 20 && this.age % 20 * 12 == 0) {
			this.heal(1);
		}

		this.inventory.inventoryTick();
		this.prevStepBobbingAmount = this.stepBobbingAmount;
		super.tickMovement();
		float f = MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
		float g = (float)Math.atan(-this.velocityY * 0.2F) * 15.0F;
		if (f > 0.1F) {
			f = 0.1F;
		}

		if (!this.onGround || this.health <= 0) {
			f = 0.0F;
		}

		if (this.onGround || this.health <= 0) {
			g = 0.0F;
		}

		this.stepBobbingAmount = this.stepBobbingAmount + (f - this.stepBobbingAmount) * 0.4F;
		this.tilt = this.tilt + (g - this.tilt) * 0.8F;
		if (this.health > 0) {
			List list = this.world.getEntities(this, this.boundingBox.expand(1.0, 0.0, 1.0));
			if (list != null) {
				for (int i = 0; i < list.size(); i++) {
					Entity entity = (Entity)list.get(i);
					if (!entity.dead) {
						this.collideWithEntity(entity);
					}
				}
			}
		}
	}

	private void collideWithEntity(Entity entity) {
		entity.onPlayerInteraction(this);
	}

	@Environment(EnvType.CLIENT)
	public int getScore() {
		return this.score;
	}

	@Override
	public void onKilledBy(Entity adversary) {
		super.onKilledBy(adversary);
		this.setBoundingBoxSpacing(0.2F, 0.2F);
		this.setPosition(this.x, this.y, this.z);
		this.velocityY = 0.1F;
		if (this.name.equals("Notch")) {
			this.dropItem(new ItemStack(Item.APPLE, 1), true);
		}

		this.inventory.dropInventory();
		if (adversary != null) {
			this.velocityX = -MathHelper.cos((this.damagedSwingDir + this.yaw) * (float) Math.PI / 180.0F) * 0.1F;
			this.velocityZ = -MathHelper.sin((this.damagedSwingDir + this.yaw) * (float) Math.PI / 180.0F) * 0.1F;
		} else {
			this.velocityX = this.velocityZ = 0.0;
		}

		this.standingEyeHeight = 0.1F;
		this.increaseStat(Stats.DEATHS, 1);
	}

	@Override
	public void updateKilledAchievement(Entity entityKilled, int score) {
		this.score += score;
		if (entityKilled instanceof PlayerEntity) {
			this.increaseStat(Stats.PLAYER_KILLS, 1);
		} else {
			this.increaseStat(Stats.MOB_KILLS, 1);
		}
	}

	public void dropSelectedItem() {
		this.dropItem(this.inventory.removeStack(this.inventory.selectedSlot, 1), false);
	}

	public void dropItem(ItemStack stack) {
		this.dropItem(stack, false);
	}

	public void dropItem(ItemStack stack, boolean throwRandomly) {
		if (stack != null) {
			ItemEntity itemEntity = new ItemEntity(this.world, this.x, this.y - 0.3F + this.getEyeHeight(), this.z, stack);
			itemEntity.pickupDelay = 40;
			float f = 0.1F;
			if (throwRandomly) {
				float g = this.random.nextFloat() * 0.5F;
				float i = this.random.nextFloat() * (float) Math.PI * 2.0F;
				itemEntity.velocityX = -MathHelper.sin(i) * g;
				itemEntity.velocityZ = MathHelper.cos(i) * g;
				itemEntity.velocityY = 0.2F;
			} else {
				f = 0.3F;
				itemEntity.velocityX = -MathHelper.sin(this.yaw / 180.0F * (float) Math.PI) * MathHelper.cos(this.pitch / 180.0F * (float) Math.PI) * f;
				itemEntity.velocityZ = MathHelper.cos(this.yaw / 180.0F * (float) Math.PI) * MathHelper.cos(this.pitch / 180.0F * (float) Math.PI) * f;
				itemEntity.velocityY = -MathHelper.sin(this.pitch / 180.0F * (float) Math.PI) * f + 0.1F;
				f = 0.02F;
				float h = this.random.nextFloat() * (float) Math.PI * 2.0F;
				f *= this.random.nextFloat();
				itemEntity.velocityX = itemEntity.velocityX + Math.cos(h) * f;
				itemEntity.velocityY = itemEntity.velocityY + (this.random.nextFloat() - this.random.nextFloat()) * 0.1F;
				itemEntity.velocityZ = itemEntity.velocityZ + Math.sin(h) * f;
			}

			this.spawnItem(itemEntity);
			this.increaseStat(Stats.DROP, 1);
		}
	}

	protected void spawnItem(ItemEntity itemEntity) {
		this.world.spawnEntity(itemEntity);
	}

	public float getBlockBreakingSpeed(Block block) {
		float f = this.inventory.getStrengthOnBlock(block);
		if (this.isInFluid(Material.WATER)) {
			f /= 5.0F;
		}

		if (!this.onGround) {
			f /= 5.0F;
		}

		return f;
	}

	public boolean canHarvest(Block block) {
		return this.inventory.isUsingEffectiveTool(block);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		NbtList nbtList = nbt.getList("Inventory");
		this.inventory.readNbt(nbtList);
		this.dimensionId = nbt.getInt("Dimension");
		this.sleeping = nbt.getBoolean("Sleeping");
		this.sleepTimer = nbt.getShort("SleepTimer");
		if (this.sleeping) {
			this.sleepingPos = new Vec3i(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z));
			this.wakeUp(true, true, false);
		}

		if (nbt.contains("SpawnX") && nbt.contains("SpawnY") && nbt.contains("SpawnZ")) {
			this.spawnPos = new Vec3i(nbt.getInt("SpawnX"), nbt.getInt("SpawnY"), nbt.getInt("SpawnZ"));
		}
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		nbt.put("Inventory", this.inventory.writeNbt(new NbtList()));
		nbt.putInt("Dimension", this.dimensionId);
		nbt.putBoolean("Sleeping", this.sleeping);
		nbt.putShort("SleepTimer", (short)this.sleepTimer);
		if (this.spawnPos != null) {
			nbt.putInt("SpawnX", this.spawnPos.x);
			nbt.putInt("SpawnY", this.spawnPos.y);
			nbt.putInt("SpawnZ", this.spawnPos.z);
		}
	}

	public void openChestScreen(Inventory inventory) {
	}

	public void openCraftingScreen(int x, int y, int z) {
	}

	public void sendPickup(Entity item, int count) {
	}

	@Override
	public float getEyeHeight() {
		return 0.12F;
	}

	protected void resetEyeHeight() {
		this.standingEyeHeight = 1.62F;
	}

	@Override
	public boolean damage(Entity damageSource, int amount) {
		this.despawnCounter = 0;
		if (this.health <= 0) {
			return false;
		}

		if (this.isSleeping() && !this.world.isRemote) {
			this.wakeUp(true, true, false);
		}

		if (damageSource instanceof MonsterEntity || damageSource instanceof ArrowEntity) {
			if (this.world.difficulty == 0) {
				amount = 0;
			}

			if (this.world.difficulty == 1) {
				amount = amount / 3 + 1;
			}

			if (this.world.difficulty == 3) {
				amount = amount * 3 / 2;
			}
		}

		if (amount == 0) {
			return false;
		}

		Entity entity = damageSource;
		if (entity instanceof ArrowEntity && ((ArrowEntity)entity).owner != null) {
			entity = ((ArrowEntity)entity).owner;
		}

		if (entity instanceof LivingEntity) {
			this.commandWolvesToAttack((LivingEntity)entity, false);
		}

		this.increaseStat(Stats.DAMAGE_TAKEN, amount);
		return super.damage(damageSource, amount);
	}

	protected boolean isPvpEnabled() {
		return false;
	}

	protected void commandWolvesToAttack(LivingEntity entity, boolean sitting) {
		if (!(entity instanceof CreeperEntity) && !(entity instanceof GhastEntity)) {
			if (entity instanceof WolfEntity) {
				WolfEntity wolfEntity3 = (WolfEntity)entity;
				if (wolfEntity3.isTamed() && this.name.equals(wolfEntity3.getOwnerName())) {
					return;
				}
			}

			if (!(entity instanceof PlayerEntity) || this.isPvpEnabled()) {
				for (Entity entity6 : this.world
					.collectEntitiesByClass(WolfEntity.class, Box.createCached(this.x, this.y, this.z, this.x + 1.0, this.y + 1.0, this.z + 1.0).expand(16.0, 4.0, 16.0))) {
					WolfEntity wolfEntity7 = (WolfEntity)entity6;
					if (wolfEntity7.isTamed()
						&& wolfEntity7.getTarget() == null
						&& this.name.equals(wolfEntity7.getOwnerName())
						&& (!sitting || !wolfEntity7.isInSittingPose())) {
						wolfEntity7.setSitting(false);
						wolfEntity7.setTarget(entity);
					}
				}
			}
		}
	}

	@Override
	protected void applyDamage(int amount) {
		int i = 25 - this.inventory.getTotalArmorDurability();
		int j = amount * i + this.damageSpill;
		this.inventory.damageArmor(amount);
		amount = j / 25;
		this.damageSpill = j % 25;
		super.applyDamage(amount);
	}

	public void openFurnaceScreen(FurnaceBlockEntity furnace) {
	}

	public void openDispenserScreen(DispenserBlockEntity dispenser) {
	}

	public void openEditSignScreen(SignBlockEntity sign) {
	}

	public void interact(Entity entity) {
		if (!entity.interact(this)) {
			ItemStack itemStack = this.getHand();
			if (itemStack != null && entity instanceof LivingEntity) {
				itemStack.useOnEntity((LivingEntity)entity);
				if (itemStack.count <= 0) {
					itemStack.onRemoved(this);
					this.clearStackInHand();
				}
			}
		}
	}

	public ItemStack getHand() {
		return this.inventory.getSelectedItem();
	}

	public void clearStackInHand() {
		this.inventory.setStack(this.inventory.selectedSlot, null);
	}

	@Override
	public double getStandingEyeHeight() {
		return this.standingEyeHeight - 0.5F;
	}

	public void swingHand() {
		this.handSwingTicks = -1;
		this.handSwinging = true;
	}

	public void attack(Entity target) {
		int i = this.inventory.getAttackDamage(target);
		if (i > 0) {
			if (this.velocityY < 0.0) {
				i++;
			}

			target.damage(this, i);
			ItemStack itemStack = this.getHand();
			if (itemStack != null && target instanceof LivingEntity) {
				itemStack.postHit((LivingEntity)target, this);
				if (itemStack.count <= 0) {
					itemStack.onRemoved(this);
					this.clearStackInHand();
				}
			}

			if (target instanceof LivingEntity) {
				if (target.isAlive()) {
					this.commandWolvesToAttack((LivingEntity)target, true);
				}

				this.increaseStat(Stats.DAMAGE_DEALT, i);
			}
		}
	}

	@Environment(EnvType.CLIENT)
	public void respawn() {
	}

	@Environment(EnvType.CLIENT)
	public abstract void spawn();

	public void onCursorStackChanged(ItemStack stack) {
	}

	@Override
	public void markDead() {
		super.markDead();
		this.playerScreenHandler.onClosed(this);
		if (this.currentScreenHandler != null) {
			this.currentScreenHandler.onClosed(this);
		}
	}

	@Override
	public boolean isInsideWall() {
		return !this.sleeping && super.isInsideWall();
	}

	public SleepAttemptResult trySleep(int x, int y, int z) {
		if (!this.world.isRemote) {
			if (this.isSleeping() || !this.isAlive()) {
				return SleepAttemptResult.OTHER_PROBLEM;
			}

			if (this.world.dimension.isNether) {
				return SleepAttemptResult.NOT_POSSIBLE_HERE;
			}

			if (this.world.canMonsterSpawn()) {
				return SleepAttemptResult.NOT_POSSIBLE_NOW;
			}

			if (Math.abs(this.x - x) > 3.0 || Math.abs(this.y - y) > 2.0 || Math.abs(this.z - z) > 3.0) {
				return SleepAttemptResult.TOO_FAR_AWAY;
			}
		}

		this.setBoundingBoxSpacing(0.2F, 0.2F);
		this.standingEyeHeight = 0.2F;
		if (this.world.isPosLoaded(x, y, z)) {
			int i = this.world.getBlockMeta(x, y, z);
			int j = BedBlock.getDirection(i);
			float f = 0.5F;
			float g = 0.5F;
			switch (j) {
				case 0:
					g = 0.9F;
					break;
				case 1:
					f = 0.1F;
					break;
				case 2:
					g = 0.1F;
					break;
				case 3:
					f = 0.9F;
			}

			this.calculateSleepOffset(j);
			this.setPosition(x + f, y + 0.9375F, z + g);
		} else {
			this.setPosition(x + 0.5F, y + 0.9375F, z + 0.5F);
		}

		this.sleeping = true;
		this.sleepTimer = 0;
		this.sleepingPos = new Vec3i(x, y, z);
		this.velocityX = this.velocityZ = this.velocityY = 0.0;
		if (!this.world.isRemote) {
			this.world.updateSleepingPlayers();
		}

		return SleepAttemptResult.OK;
	}

	private void calculateSleepOffset(int bedDirection) {
		this.sleepOffsetX = 0.0F;
		this.sleepOffsetZ = 0.0F;
		switch (bedDirection) {
			case 0:
				this.sleepOffsetZ = -1.8F;
				break;
			case 1:
				this.sleepOffsetX = 1.8F;
				break;
			case 2:
				this.sleepOffsetZ = 1.8F;
				break;
			case 3:
				this.sleepOffsetX = -1.8F;
		}
	}

	public void wakeUp(boolean resetSleepTimer, boolean updateSleepingPlayers, boolean setSpawnPos) {
		this.setBoundingBoxSpacing(0.6F, 1.8F);
		this.resetEyeHeight();
		Vec3i vec3i4 = this.sleepingPos;
		Vec3i vec3i5 = this.sleepingPos;
		if (vec3i4 != null && this.world.getBlockId(vec3i4.x, vec3i4.y, vec3i4.z) == Block.BED.id) {
			BedBlock.updateState(this.world, vec3i4.x, vec3i4.y, vec3i4.z, false);
			vec3i5 = BedBlock.findWakeUpPosition(this.world, vec3i4.x, vec3i4.y, vec3i4.z, 0);
			if (vec3i5 == null) {
				vec3i5 = new Vec3i(vec3i4.x, vec3i4.y + 1, vec3i4.z);
			}

			this.setPosition(vec3i5.x + 0.5F, vec3i5.y + this.standingEyeHeight + 0.1F, vec3i5.z + 0.5F);
		}

		this.sleeping = false;
		if (!this.world.isRemote && updateSleepingPlayers) {
			this.world.updateSleepingPlayers();
		}

		if (resetSleepTimer) {
			this.sleepTimer = 0;
		} else {
			this.sleepTimer = 100;
		}

		if (setSpawnPos) {
			this.setSpawnPos(this.sleepingPos);
		}
	}

	private boolean isSleepingInBed() {
		return this.world.getBlockId(this.sleepingPos.x, this.sleepingPos.y, this.sleepingPos.z) == Block.BED.id;
	}

	public static Vec3i findRespawnPosition(World world, Vec3i spawnPos) {
		ChunkSource chunkSource = world.getChunkSource();
		chunkSource.loadChunk(spawnPos.x - 3 >> 4, spawnPos.z - 3 >> 4);
		chunkSource.loadChunk(spawnPos.x + 3 >> 4, spawnPos.z - 3 >> 4);
		chunkSource.loadChunk(spawnPos.x - 3 >> 4, spawnPos.z + 3 >> 4);
		chunkSource.loadChunk(spawnPos.x + 3 >> 4, spawnPos.z + 3 >> 4);
		return world.getBlockId(spawnPos.x, spawnPos.y, spawnPos.z) != Block.BED.id
			? null
			: BedBlock.findWakeUpPosition(world, spawnPos.x, spawnPos.y, spawnPos.z, 0);
	}

	@Environment(EnvType.CLIENT)
	public float getSleepingRotation() {
		if (this.sleepingPos != null) {
			int i = this.world.getBlockMeta(this.sleepingPos.x, this.sleepingPos.y, this.sleepingPos.z);
			int j = BedBlock.getDirection(i);
			switch (j) {
				case 0:
					return 90.0F;
				case 1:
					return 0.0F;
				case 2:
					return 270.0F;
				case 3:
					return 180.0F;
			}
		}

		return 0.0F;
	}

	@Override
	public boolean isSleeping() {
		return this.sleeping;
	}

	public boolean isFullyAsleep() {
		return this.sleeping && this.sleepTimer >= 100;
	}

	@Environment(EnvType.CLIENT)
	public int getSleepTimer() {
		return this.sleepTimer;
	}

	public void sendMessage(String message) {
	}

	public Vec3i getSpawnPos() {
		return this.spawnPos;
	}

	public void setSpawnPos(Vec3i spawnPos) {
		if (spawnPos != null) {
			this.spawnPos = new Vec3i(spawnPos);
		} else {
			this.spawnPos = null;
		}
	}

	public void incrementStat(Stat stat) {
		this.increaseStat(stat, 1);
	}

	public void increaseStat(Stat stat, int amount) {
	}

	@Override
	protected void jump() {
		super.jump();
		this.increaseStat(Stats.JUMP, 1);
	}

	@Override
	public void travel(float x, float z) {
		double d = this.x;
		double e = this.y;
		double f = this.z;
		super.travel(x, z);
		this.updateMovementStats(this.x - d, this.y - e, this.z - f);
	}

	private void updateMovementStats(double x, double y, double z) {
		if (this.vehicle == null) {
			if (this.isInFluid(Material.WATER)) {
				int i = Math.round(MathHelper.sqrt(x * x + y * y + z * z) * 100.0F);
				if (i > 0) {
					this.increaseStat(Stats.DIVE_ONE_CM, i);
				}
			} else if (this.isSubmergedInWater()) {
				int j = Math.round(MathHelper.sqrt(x * x + z * z) * 100.0F);
				if (j > 0) {
					this.increaseStat(Stats.SWIM_ONE_CM, j);
				}
			} else if (this.isOnLadder()) {
				if (y > 0.0) {
					this.increaseStat(Stats.CLIMB_ONE_CM, (int)Math.round(y * 100.0));
				}
			} else if (this.onGround) {
				int k = Math.round(MathHelper.sqrt(x * x + z * z) * 100.0F);
				if (k > 0) {
					this.increaseStat(Stats.WALK_ONE_CM, k);
				}
			} else {
				int l = Math.round(MathHelper.sqrt(x * x + z * z) * 100.0F);
				if (l > 25) {
					this.increaseStat(Stats.FLY_ONE_CM, l);
				}
			}
		}
	}

	private void increaseRidingMotionStats(double deltaX, double deltaY, double deltaZ) {
		if (this.vehicle != null) {
			int i = Math.round(MathHelper.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ) * 100.0F);
			if (i > 0) {
				if (this.vehicle instanceof MinecartEntity) {
					this.increaseStat(Stats.MINECART_ONE_CM, i);
					if (this.ridingStartPos == null) {
						this.ridingStartPos = new Vec3i(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z));
					} else if (this.ridingStartPos.distanceTo(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z)) >= 1000.0) {
						this.increaseStat(Achievements.CRAFT_RAIL, 1);
					}
				} else if (this.vehicle instanceof BoatEntity) {
					this.increaseStat(Stats.BOAT_ONE_CM, i);
				} else if (this.vehicle instanceof PigEntity) {
					this.increaseStat(Stats.PIG_ONE_CM, i);
				}
			}
		}
	}

	@Override
	protected void onLanding(float fallDistance) {
		if (fallDistance >= 2.0F) {
			this.increaseStat(Stats.FALL_ONE_CM, (int)Math.round(fallDistance * 100.0));
		}

		super.onLanding(fallDistance);
	}

	@Override
	public void onKilledOther(LivingEntity other) {
		if (other instanceof MonsterEntity) {
			this.incrementStat(Achievements.KILL_ENEMY);
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getItemStackTextureId(ItemStack stack) {
		int i = super.getItemStackTextureId(stack);
		if (stack.itemId == Item.FISHING_ROD.id && this.fishHook != null) {
			i = stack.getTextureId() + 16;
		}

		return i;
	}

	@Override
	public void tickPortalCooldown() {
		if (this.portalCooldown > 0) {
			this.portalCooldown = 10;
		} else {
			this.inTeleportationState = true;
		}
	}
}
