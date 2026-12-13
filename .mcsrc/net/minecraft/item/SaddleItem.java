package net.minecraft.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.PigEntity;

public class SaddleItem extends Item {
	public SaddleItem(int i) {
		super(i);
		this.maxCount = 1;
	}

	@Override
	public void useOnEntity(ItemStack stack, LivingEntity entity) {
		if (entity instanceof PigEntity) {
			PigEntity pigEntity = (PigEntity)entity;
			if (!pigEntity.isSaddled()) {
				pigEntity.setSaddled(true);
				stack.count--;
			}
		}
	}

	@Override
	public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		this.useOnEntity(stack, target);
		return true;
	}
}
