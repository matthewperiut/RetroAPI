package net.minecraft.item;

import net.minecraft.block.RailBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.world.World;

public class MinecartItem extends Item {
	public int type;

	public MinecartItem(int id, int type) {
		super(id);
		this.maxCount = 1;
		this.type = type;
	}

	@Override
	public boolean useOnBlock(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side) {
		int i = world.getBlockId(x, y, z);
		if (RailBlock.isRail(i)) {
			if (!world.isRemote) {
				world.spawnEntity(new MinecartEntity(world, x + 0.5F, y + 0.5F, z + 0.5F, this.type));
			}

			stack.count--;
			return true;
		} else {
			return false;
		}
	}
}
