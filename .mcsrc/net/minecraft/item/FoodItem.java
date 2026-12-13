package net.minecraft.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class FoodItem extends Item {
	private int healthRestored;
	private boolean meat;

	public FoodItem(int id, int healthRestored, boolean meat) {
		super(id);
		this.healthRestored = healthRestored;
		this.meat = (boolean)meat;
		this.maxCount = 1;
	}

	@Override
	public ItemStack use(ItemStack stack, World world, PlayerEntity user) {
		stack.count--;
		user.heal(this.healthRestored);
		return stack;
	}

	public int getHealthRestored() {
		return this.healthRestored;
	}

	public boolean isMeat() {
		return this.meat;
	}
}
