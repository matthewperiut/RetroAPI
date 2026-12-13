package net.minecraft.item;

import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class BedItem extends Item {
	public BedItem(int i) {
		super(i);
	}

	@Override
	public boolean useOnBlock(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side) {
		if (side != 1) {
			return false;
		}

		y++;
		BedBlock bedBlock = (BedBlock)Block.BED;
		int i = MathHelper.floor(user.yaw * 4.0F / 360.0F + 0.5) & 3;
		int j = 0;
		int k = 0;
		if (i == 0) {
			k = 1;
		}

		if (i == 1) {
			j = -1;
		}

		if (i == 2) {
			k = -1;
		}

		if (i == 3) {
			j = 1;
		}

		if (world.isAir(x, y, z) && world.isAir(x + j, y, z + k) && world.shouldSuffocate(x, y - 1, z) && world.shouldSuffocate(x + j, y - 1, z + k)) {
			world.setBlock(x, y, z, bedBlock.id, i);
			world.setBlock(x + j, y, z + k, bedBlock.id, i + 8);
			stack.count--;
			return true;
		} else {
			return false;
		}
	}
}
