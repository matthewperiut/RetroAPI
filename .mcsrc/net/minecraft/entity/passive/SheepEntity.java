package net.minecraft.entity.passive;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

public class SheepEntity extends AnimalEntity {
	public static final float[][] COLORS = new float[][]{
		{1.0F, 1.0F, 1.0F},
		{0.95F, 0.7F, 0.2F},
		{0.9F, 0.5F, 0.85F},
		{0.6F, 0.7F, 0.95F},
		{0.9F, 0.9F, 0.2F},
		{0.5F, 0.8F, 0.1F},
		{0.95F, 0.7F, 0.8F},
		{0.3F, 0.3F, 0.3F},
		{0.6F, 0.6F, 0.6F},
		{0.3F, 0.6F, 0.7F},
		{0.7F, 0.4F, 0.9F},
		{0.2F, 0.4F, 0.8F},
		{0.5F, 0.4F, 0.3F},
		{0.4F, 0.5F, 0.2F},
		{0.8F, 0.3F, 0.3F},
		{0.1F, 0.1F, 0.1F}
	};

	public SheepEntity(World world) {
		super(world);
		this.texture = "/mob/sheep.png";
		this.setBoundingBoxSpacing(0.9F, 1.3F);
	}

	@Override
	protected void initDataTracker() {
		super.initDataTracker();
		this.dataTracker.startTracking(16, new Byte((byte)0));
	}

	@Override
	public boolean damage(Entity damageSource, int amount) {
		return super.damage(damageSource, amount);
	}

	@Override
	protected void dropItems() {
		if (!this.isSheared()) {
			this.dropItem(new ItemStack(Block.WOOL.id, 1, this.getColor()), 0.0F);
		}
	}

	@Override
	protected int getDroppedItemId() {
		return Block.WOOL.id;
	}

	@Override
	public boolean interact(PlayerEntity player) {
		ItemStack itemStack = player.inventory.getSelectedItem();
		if (itemStack != null && itemStack.itemId == Item.SHEARS.id && !this.isSheared()) {
			if (!this.world.isRemote) {
				this.setSheared(true);
				int i = 2 + this.random.nextInt(3);

				for (int j = 0; j < i; j++) {
					ItemEntity itemEntity = this.dropItem(new ItemStack(Block.WOOL.id, 1, this.getColor()), 1.0F);
					itemEntity.velocityY = itemEntity.velocityY + this.random.nextFloat() * 0.05F;
					itemEntity.velocityX = itemEntity.velocityX + (this.random.nextFloat() - this.random.nextFloat()) * 0.1F;
					itemEntity.velocityZ = itemEntity.velocityZ + (this.random.nextFloat() - this.random.nextFloat()) * 0.1F;
				}
			}

			itemStack.damage(1, player);
		}

		return false;
	}

	@Override
	public void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		nbt.putBoolean("Sheared", this.isSheared());
		nbt.putByte("Color", (byte)this.getColor());
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		this.setSheared(nbt.getBoolean("Sheared"));
		this.setColor(nbt.getByte("Color"));
	}

	@Override
	protected String getRandomSound() {
		return "mob.sheep";
	}

	@Override
	protected String getHurtSound() {
		return "mob.sheep";
	}

	@Override
	protected String getDeathSound() {
		return "mob.sheep";
	}

	public int getColor() {
		return this.dataTracker.getByte(16) & 15;
	}

	public void setColor(int color) {
		int i = this.dataTracker.getByte(16);
		this.dataTracker.set(16, (byte)(i & 240 | color & 15));
	}

	public boolean isSheared() {
		return (this.dataTracker.getByte(16) & 16) != 0;
	}

	public void setSheared(boolean sheared) {
		int i = this.dataTracker.getByte(16);
		if (sheared) {
			this.dataTracker.set(16, (byte)(i | 16));
		} else {
			this.dataTracker.set(16, (byte)(i & -17));
		}
	}

	public static int generateDefaultColor(Random random) {
		int i = random.nextInt(100);
		if (i < 5) {
			return 15;
		} else if (i < 10) {
			return 7;
		} else if (i < 15) {
			return 8;
		} else if (i < 18) {
			return 12;
		} else {
			return random.nextInt(500) == 0 ? 6 : 0;
		}
	}
}
