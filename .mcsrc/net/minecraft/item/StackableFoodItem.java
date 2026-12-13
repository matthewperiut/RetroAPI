package net.minecraft.item;

public class StackableFoodItem extends FoodItem {
	public StackableFoodItem(int id, int healthRestored, boolean meat, int maxCount) {
		super(id, healthRestored, (boolean)meat);
		this.maxCount = maxCount;
	}
}
