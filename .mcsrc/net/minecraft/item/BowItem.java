package net.minecraft.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.world.World;

public class BowItem extends Item {
	public BowItem(int i) {
		super(i);
		this.maxCount = 1;
	}

	@Override
	public ItemStack use(ItemStack stack, World world, PlayerEntity user) {
		if (user.inventory.remove(Item.ARROW.id)) {
			world.playSound(user, "random.bow", 1.0F, 1.0F / (random.nextFloat() * 0.4F + 0.8F));
			if (!world.isRemote) {
				world.spawnEntity(new ArrowEntity(world, user));
			}
		}

		return stack;
	}
}
