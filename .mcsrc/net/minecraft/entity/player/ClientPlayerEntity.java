package net.minecraft.entity.player;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.achievement.Achievement;
import net.minecraft.achievement.Achievements;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ingame.CraftingScreen;
import net.minecraft.client.gui.screen.ingame.DispenserScreen;
import net.minecraft.client.gui.screen.ingame.DoubleChestScreen;
import net.minecraft.client.gui.screen.ingame.FurnaceScreen;
import net.minecraft.client.gui.screen.ingame.SignEditScreen;
import net.minecraft.client.input.Input;
import net.minecraft.client.particle.PickupParticle;
import net.minecraft.client.util.Session;
import net.minecraft.client.util.SmoothUtil;
import net.minecraft.entity.Entity;
import net.minecraft.inventory.Inventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.stat.Stat;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class ClientPlayerEntity extends PlayerEntity {
	public Input input;
	protected Minecraft minecraft;
	private SmoothUtil f_31246017 = new SmoothUtil();
	private SmoothUtil f_98635152 = new SmoothUtil();
	private SmoothUtil f_30126893 = new SmoothUtil();

	public ClientPlayerEntity(Minecraft minecraft, World world, Session session, int dimensionId) {
		super(world);
		this.minecraft = minecraft;
		this.dimensionId = dimensionId;
		if (session != null && session.username != null && session.username.length() > 0) {
			this.skinUrl = "http://s3.amazonaws.com/MinecraftSkins/" + session.username + ".png";
		}

		this.name = session.username;
	}

	@Override
	public void move(double dx, double dy, double dz) {
		super.move(dx, dy, dz);
	}

	@Override
	public void tickLiving() {
		super.tickLiving();
		this.sidewaysSpeed = this.input.movementSideways;
		this.forwardSpeed = this.input.movementForward;
		this.jumping = this.input.jumping;
	}

	@Override
	public void tickMovement() {
		if (!this.minecraft.stats.hasAchievement(Achievements.OPEN_INVENTORY)) {
			this.minecraft.toast.setTutorial(Achievements.OPEN_INVENTORY);
		}

		this.lastScreenDistortion = this.changeDimensionCooldown;
		if (this.inTeleportationState) {
			if (!this.world.isRemote && this.vehicle != null) {
				this.setVehicle(null);
			}

			if (this.minecraft.currentScreen != null) {
				this.minecraft.setScreen(null);
			}

			if (this.changeDimensionCooldown == 0.0F) {
				this.minecraft.soundManager.playSound("portal.trigger", 1.0F, this.random.nextFloat() * 0.4F + 0.8F);
			}

			this.changeDimensionCooldown += 0.0125F;
			if (this.changeDimensionCooldown >= 1.0F) {
				this.changeDimensionCooldown = 1.0F;
				if (!this.world.isRemote) {
					this.portalCooldown = 10;
					this.minecraft.soundManager.playSound("portal.travel", 1.0F, this.random.nextFloat() * 0.4F + 0.8F);
					this.minecraft.changeDimension();
				}
			}

			this.inTeleportationState = false;
		} else {
			if (this.changeDimensionCooldown > 0.0F) {
				this.changeDimensionCooldown -= 0.05F;
			}

			if (this.changeDimensionCooldown < 0.0F) {
				this.changeDimensionCooldown = 0.0F;
			}
		}

		if (this.portalCooldown > 0) {
			this.portalCooldown--;
		}

		this.input.update(this);
		if (this.input.sneaking && this.cameraOffset < 0.2F) {
			this.cameraOffset = 0.2F;
		}

		this.pushOutOfBlock(this.x - this.width * 0.35, this.boundingBox.minY + 0.5, this.z + this.width * 0.35);
		this.pushOutOfBlock(this.x - this.width * 0.35, this.boundingBox.minY + 0.5, this.z - this.width * 0.35);
		this.pushOutOfBlock(this.x + this.width * 0.35, this.boundingBox.minY + 0.5, this.z - this.width * 0.35);
		this.pushOutOfBlock(this.x + this.width * 0.35, this.boundingBox.minY + 0.5, this.z + this.width * 0.35);
		super.tickMovement();
	}

	public void releaseAllKeys() {
		this.input.reset();
	}

	public void updateKey(int key, boolean state) {
		this.input.updateKey(key, (boolean)state);
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		nbt.putInt("Score", this.score);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		this.score = nbt.getInt("Score");
	}

	@Override
	public void closeHandledScreen() {
		super.closeHandledScreen();
		this.minecraft.setScreen(null);
	}

	@Override
	public void openEditSignScreen(SignBlockEntity sign) {
		this.minecraft.setScreen(new SignEditScreen(sign));
	}

	@Override
	public void openChestScreen(Inventory inventory) {
		this.minecraft.setScreen(new DoubleChestScreen(this.inventory, inventory));
	}

	@Override
	public void openCraftingScreen(int x, int y, int z) {
		this.minecraft.setScreen(new CraftingScreen(this.inventory, this.world, x, y, z));
	}

	@Override
	public void openFurnaceScreen(FurnaceBlockEntity furnace) {
		this.minecraft.setScreen(new FurnaceScreen(this.inventory, furnace));
	}

	@Override
	public void openDispenserScreen(DispenserBlockEntity dispenser) {
		this.minecraft.setScreen(new DispenserScreen(this.inventory, dispenser));
	}

	@Override
	public void sendPickup(Entity item, int count) {
		this.minecraft.particleManager.addParticle(new PickupParticle(this.minecraft.world, item, this, -0.5F));
	}

	public int getTotalArmorDurability() {
		return this.inventory.getTotalArmorDurability();
	}

	public void sendChatMessage(String message) {
	}

	@Override
	public boolean isSneaking() {
		return this.input.sneaking && !this.sleeping;
	}

	public void damageTo(int health) {
		int i = this.health - health;
		if (i <= 0) {
			this.health = health;
			if (i < 0) {
				this.hearts = this.maxHealth / 2;
			}
		} else {
			this.prevHealth = i;
			this.lastHealth = this.health;
			this.hearts = this.maxHealth;
			this.applyDamage(i);
			this.hurtTime = this.damagedTime = 10;
		}
	}

	@Override
	public void respawn() {
		this.minecraft.respawnPlayer(false, 0);
	}

	@Override
	public void spawn() {
	}

	@Override
	public void sendMessage(String message) {
		this.minecraft.inGameHud.addTranslatedChatMessage(message);
	}

	@Override
	public void increaseStat(Stat stat, int amount) {
		if (stat != null) {
			if (stat.isAchievement()) {
				Achievement achievement = (Achievement)stat;
				if (achievement.parent == null || this.minecraft.stats.hasAchievement(achievement.parent)) {
					if (!this.minecraft.stats.hasAchievement(achievement)) {
						this.minecraft.toast.set(achievement);
					}

					this.minecraft.stats.increment(stat, amount);
				}
			} else {
				this.minecraft.stats.increment(stat, amount);
			}
		}
	}

	private boolean shouldSuffocate(int x, int y, int z) {
		return this.world.shouldSuffocate(x, y, z);
	}

	@Override
	protected boolean pushOutOfBlock(double x, double y, double z) {
		int i = MathHelper.floor(x);
		int j = MathHelper.floor(y);
		int k = MathHelper.floor(z);
		double d = x - i;
		double e = z - k;
		if (this.shouldSuffocate(i, j, k) || this.shouldSuffocate(i, j + 1, k)) {
			int l = !this.shouldSuffocate(i - 1, j, k) && !this.shouldSuffocate(i - 1, j + 1, k) ? 1 : 0;
			int m = !this.shouldSuffocate(i + 1, j, k) && !this.shouldSuffocate(i + 1, j + 1, k) ? 1 : 0;
			int n = !this.shouldSuffocate(i, j, k - 1) && !this.shouldSuffocate(i, j + 1, k - 1) ? 1 : 0;
			int o = !this.shouldSuffocate(i, j, k + 1) && !this.shouldSuffocate(i, j + 1, k + 1) ? 1 : 0;
			int p = -1;
			double f14 = 9999.0;
			if (l != 0 && d < f14) {
				f14 = d;
				p = 0;
			}

			if (m != 0 && 1.0 - d < f14) {
				f14 = 1.0 - d;
				p = 1;
			}

			if (n != 0 && e < f14) {
				f14 = e;
				p = 4;
			}

			if (o != 0 && 1.0 - e < f14) {
				f14 = 1.0 - e;
				p = 5;
			}

			float f15 = 0.1F;
			if (p == 0) {
				this.velocityX = -f15;
			}

			if (p == 1) {
				this.velocityX = f15;
			}

			if (p == 4) {
				this.velocityZ = -f15;
			}

			if (p == 5) {
				this.velocityZ = f15;
			}
		}

		return false;
	}
}
