package net.minecraft.client.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class OtherPlayerEntity extends PlayerEntity {
	private int lerpSteps;
	private double lerpX;
	private double lerpY;
	private double lerpZ;
	private double lerpYaw;
	private double lerpPitch;
	float f_58709213 = 0.0F;

	public OtherPlayerEntity(World world, String name) {
		super(world);
		this.name = name;
		this.standingEyeHeight = 0.0F;
		this.stepHeight = 0.0F;
		if (name != null && name.length() > 0) {
			this.skinUrl = "http://s3.amazonaws.com/MinecraftSkins/" + name + ".png";
		}

		this.noClip = true;
		this.sleepOffsetY = 0.25F;
		this.renderDistanceMultiplier = 10.0;
	}

	@Override
	protected void resetEyeHeight() {
		this.standingEyeHeight = 0.0F;
	}

	@Override
	public boolean damage(Entity damageSource, int amount) {
		return true;
	}

	@Override
	public void setPositionAndAnglesAvoidEntities(double x, double y, double z, float pitch, float yaw, int interpolationSteps) {
		this.lerpX = x;
		this.lerpY = y;
		this.lerpZ = z;
		this.lerpYaw = pitch;
		this.lerpPitch = yaw;
		this.lerpSteps = interpolationSteps;
	}

	@Override
	public void tick() {
		this.sleepOffsetY = 0.0F;
		super.tick();
		this.lastWalkAnimationSpeed = this.walkAnimationSpeed;
		double d = this.x - this.prevX;
		double e = this.z - this.prevZ;
		float f = MathHelper.sqrt(d * d + e * e) * 4.0F;
		if (f > 1.0F) {
			f = 1.0F;
		}

		this.walkAnimationSpeed = this.walkAnimationSpeed + (f - this.walkAnimationSpeed) * 0.4F;
		this.walkAnimationProgress = this.walkAnimationProgress + this.walkAnimationSpeed;
	}

	@Override
	public float getShadowRadius() {
		return 0.0F;
	}

	@Override
	public void tickMovement() {
		super.tickLiving();
		if (this.lerpSteps > 0) {
			double d = this.x + (this.lerpX - this.x) / this.lerpSteps;
			double e = this.y + (this.lerpY - this.y) / this.lerpSteps;
			double f5 = this.z + (this.lerpZ - this.z) / this.lerpSteps;
			double g6 = this.lerpYaw - this.yaw;

			while (g6 < -180.0) {
				g6 += 360.0;
			}

			while (g6 >= 180.0) {
				g6 -= 360.0;
			}

			this.yaw = (float)(this.yaw + g6 / this.lerpSteps);
			this.pitch = (float)(this.pitch + (this.lerpPitch - this.pitch) / this.lerpSteps);
			this.lerpSteps--;
			this.setPosition(d, e, f5);
			this.setRotation(this.yaw, this.pitch);
		}

		this.prevStepBobbingAmount = this.stepBobbingAmount;
		float f2 = MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
		float g3 = (float)Math.atan(-this.velocityY * 0.2F) * 15.0F;
		if (f2 > 0.1F) {
			f2 = 0.1F;
		}

		if (!this.onGround || this.health <= 0) {
			f2 = 0.0F;
		}

		if (this.onGround || this.health <= 0) {
			g3 = 0.0F;
		}

		this.stepBobbingAmount = this.stepBobbingAmount + (f2 - this.stepBobbingAmount) * 0.4F;
		this.tilt = this.tilt + (g3 - this.tilt) * 0.8F;
	}

	@Override
	public void setEquipmentStack(int armorSlot, int itemId, int meta) {
		Object object = null;
		if (itemId >= 0) {
			object = new ItemStack(itemId, 1, meta);
		}

		if (armorSlot == 0) {
			this.inventory.main[this.inventory.selectedSlot] = (ItemStack)object;
		} else {
			this.inventory.armor[armorSlot - 1] = (ItemStack)object;
		}
	}

	@Override
	public void spawn() {
	}
}
