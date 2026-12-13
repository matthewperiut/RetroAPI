package net.minecraft.entity.passive;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

public class CowEntity extends AnimalEntity {
	public CowEntity(World world) {
		super(world);
		this.texture = "/mob/cow.png";
		this.setBoundingBoxSpacing(0.9F, 1.3F);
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
	protected String getRandomSound() {
		return "mob.cow";
	}

	@Override
	protected String getHurtSound() {
		return "mob.cowhurt";
	}

	@Override
	protected String getDeathSound() {
		return "mob.cowhurt";
	}

	@Override
	protected float getSoundVolume() {
		return 0.4F;
	}

	@Override
	protected int getDroppedItemId() {
		return Item.LEATHER.id;
	}

	@Override
	public boolean interact(PlayerEntity player) {
		ItemStack itemStack = player.inventory.getSelectedItem();
		if (itemStack != null && itemStack.itemId == Item.BUCKET.id) {
			player.inventory.setStack(player.inventory.selectedSlot, new ItemStack(Item.MILK_BUCKET));
			return true;
		} else {
			return false;
		}
	}
}
