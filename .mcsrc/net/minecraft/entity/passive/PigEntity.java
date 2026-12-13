package net.minecraft.entity.passive;

import net.minecraft.achievement.Achievements;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.mob.PigZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

public class PigEntity extends AnimalEntity {
	public PigEntity(World world) {
		super(world);
		this.texture = "/mob/pig.png";
		this.setBoundingBoxSpacing(0.9F, 0.9F);
	}

	@Override
	protected void initDataTracker() {
		this.dataTracker.startTracking(16, (byte)0);
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		nbt.putBoolean("Saddle", this.isSaddled());
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		this.setSaddled(nbt.getBoolean("Saddle"));
	}

	@Override
	protected String getRandomSound() {
		return "mob.pig";
	}

	@Override
	protected String getHurtSound() {
		return "mob.pig";
	}

	@Override
	protected String getDeathSound() {
		return "mob.pigdeath";
	}

	@Override
	public boolean interact(PlayerEntity player) {
		if (!this.isSaddled() || this.world.isRemote || this.passenger != null && this.passenger != player) {
			return false;
		}

		player.setVehicle(this);
		return true;
	}

	@Override
	protected int getDroppedItemId() {
		return this.fireTicks > 0 ? Item.COOKED_PORKCHOP.id : Item.RAW_PORKCHOP.id;
	}

	public boolean isSaddled() {
		return (this.dataTracker.getByte(16) & 1) != 0;
	}

	public void setSaddled(boolean saddled) {
		if (saddled) {
			this.dataTracker.set(16, (byte)1);
		} else {
			this.dataTracker.set(16, (byte)0);
		}
	}

	@Override
	public void onStruckByLightning(LightningEntity lightning) {
		if (!this.world.isRemote) {
			PigZombieEntity pigZombieEntity = new PigZombieEntity(this.world);
			pigZombieEntity.setPositionAndAnglesKeepPrevAngles(this.x, this.y, this.z, this.yaw, this.pitch);
			this.world.spawnEntity(pigZombieEntity);
			this.markDead();
		}
	}

	@Override
	protected void onLanding(float fallDistance) {
		super.onLanding(fallDistance);
		if (fallDistance > 5.0F && this.passenger instanceof PlayerEntity) {
			((PlayerEntity)this.passenger).incrementStat(Achievements.FLY_PIG);
		}
	}
}
