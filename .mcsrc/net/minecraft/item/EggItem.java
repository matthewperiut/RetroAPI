package net.minecraft.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.world.World;

public class EggItem extends Item {
	public EggItem(int i) {
		super(i);
		this.maxCount = 16;
	}

	@Override
	public ItemStack use(ItemStack stack, World world, PlayerEntity user) {
		stack.count--;
		world.playSound(user, "random.bow", 0.5F, 0.4F / (random.nextFloat() * 0.4F + 0.8F));
		if (!world.isRemote) {
			world.spawnEntity(new EggEntity(world, user));
		}

		return stack;
	}
}
