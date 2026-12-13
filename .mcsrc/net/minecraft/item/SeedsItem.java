package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class SeedsItem extends Item {
	private int cropBlockId;

	public SeedsItem(int id, int cropBlockId) {
		super(id);
		this.cropBlockId = cropBlockId;
	}

	@Override
	public boolean useOnBlock(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side) {
		if (side != 1) {
			return false;
		} else {
			int i = world.getBlockId(x, y, z);
			if (i == Block.FARMLAND.id && world.isAir(x, y + 1, z)) {
				world.setBlock(x, y + 1, z, this.cropBlockId);
				stack.count--;
				return true;
			} else {
				return false;
			}
		}
	}
}
