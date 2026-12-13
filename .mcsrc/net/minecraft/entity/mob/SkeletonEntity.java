package net.minecraft.entity.mob;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class SkeletonEntity extends MonsterEntity {
	private static final ItemStack heldItem = new ItemStack(Item.BOW, 1);

	public SkeletonEntity(World world) {
		super(world);
		this.texture = "/mob/skeleton.png";
	}

	@Override
	protected String getRandomSound() {
		return "mob.skeleton";
	}

	@Override
	protected String getHurtSound() {
		return "mob.skeletonhurt";
	}

	@Override
	protected String getDeathSound() {
		return "mob.skeletonhurt";
	}

	@Override
	public void tickMovement() {
		if (this.world.canMonsterSpawn()) {
			float f = this.getBrightnessAtEyes(1.0F);
			if (f > 0.5F
				&& this.world.hasSkyLight(MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z))
				&& this.random.nextFloat() * 30.0F < (f - 0.4F) * 2.0F) {
				this.fireTicks = 300;
			}
		}

		super.tickMovement();
	}

	@Override
	protected void attack(Entity other, float distance) {
		if (distance < 10.0F) {
			double d = other.x - this.x;
			double e = other.z - this.z;
			if (this.attackCooldown == 0) {
				ArrowEntity arrowEntity = new ArrowEntity(this.world, this);
				arrowEntity.y += 1.4F;
				double f6 = other.y + other.getEyeHeight() - 0.2F - arrowEntity.y;
				float f7 = MathHelper.sqrt(d * d + e * e) * 0.2F;
				this.world.playSound(this, "random.bow", 1.0F, 1.0F / (this.random.nextFloat() * 0.4F + 0.8F));
				this.world.spawnEntity(arrowEntity);
				arrowEntity.setVelocity(d, f6 + f7, e, 0.6F, 12.0F);
				this.attackCooldown = 30;
			}

			this.yaw = (float)(Math.atan2(e, d) * 180.0 / (float) Math.PI) - 90.0F;
			this.movementBlocked = true;
		}
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
	}

	@Override
	protected int getDroppedItemId() {
		return Item.ARROW.id;
	}

	@Override
	protected void dropItems() {
		int i = this.random.nextInt(3);

		for (int j = 0; j < i; j++) {
			this.dropItem(Item.ARROW.id, 1);
		}

		i = this.random.nextInt(3);

		for (int var4 = 0; var4 < i; var4++) {
			this.dropItem(Item.BONE.id, 1);
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public ItemStack getHeldItem() {
		return heldItem;
	}
}
