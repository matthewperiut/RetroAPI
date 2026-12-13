package net.minecraft.item;

import net.minecraft.entity.decoration.painting.PaintingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class PaintingItem extends Item {
	public PaintingItem(int i) {
		super(i);
	}

	@Override
	public boolean useOnBlock(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side) {
		if (side == 0) {
			return false;
		}

		if (side == 1) {
			return false;
		}

		int i = 0;
		if (side == 4) {
			i = 1;
		}

		if (side == 3) {
			i = 2;
		}

		if (side == 5) {
			i = 3;
		}

		PaintingEntity paintingEntity = new PaintingEntity(world, x, y, z, i);
		if (paintingEntity.canStayAttached()) {
			if (!world.isRemote) {
				world.spawnEntity(paintingEntity);
			}

			stack.count--;
		}

		return true;
	}
}
