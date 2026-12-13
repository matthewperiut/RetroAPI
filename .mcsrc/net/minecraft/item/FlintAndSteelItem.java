package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class FlintAndSteelItem extends Item {
	public FlintAndSteelItem(int i) {
		super(i);
		this.maxCount = 1;
		this.setMaxDamage(64);
	}

	@Override
	public boolean useOnBlock(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side) {
		if (side == 0) {
			y--;
		}

		if (side == 1) {
			y++;
		}

		if (side == 2) {
			z--;
		}

		if (side == 3) {
			z++;
		}

		if (side == 4) {
			x--;
		}

		if (side == 5) {
			x++;
		}

		int i = world.getBlockId(x, y, z);
		if (i == 0) {
			world.playSound(x + 0.5, y + 0.5, z + 0.5, "fire.ignite", 1.0F, random.nextFloat() * 0.4F + 0.8F);
			world.setBlock(x, y, z, Block.FIRE.id);
		}

		stack.damage(1, user);
		return true;
	}
}
