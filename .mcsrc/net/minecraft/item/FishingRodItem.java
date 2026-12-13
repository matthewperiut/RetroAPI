package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.world.World;

public class FishingRodItem extends Item {
	public FishingRodItem(int i) {
		super(i);
		this.setMaxDamage(64);
		this.setMaxCount(1);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isHandheld() {
		return true;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isHandheldRod() {
		return true;
	}

	@Override
	public ItemStack use(ItemStack stack, World world, PlayerEntity user) {
		if (user.fishHook != null) {
			int i = user.fishHook.use();
			stack.damage(i, user);
			user.swingHand();
		} else {
			world.playSound(user, "random.bow", 0.5F, 0.4F / (random.nextFloat() * 0.4F + 0.8F));
			if (!world.isRemote) {
				world.spawnEntity(new FishingBobberEntity(world, user));
			}

			user.swingHand();
		}

		return stack;
	}
}
