package net.minecraft.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class MushroomStewItem extends FoodItem {
	public MushroomStewItem(int id, int healthRestored) {
		super(id, healthRestored, false);
	}

	@Override
	public ItemStack use(ItemStack stack, World world, PlayerEntity user) {
		super.use(stack, world, user);
		return new ItemStack(Item.BOWL);
	}
}
