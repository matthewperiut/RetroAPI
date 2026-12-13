package net.minecraft.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class SecondaryBlockItem extends Item {
	private int blockId;

	public SecondaryBlockItem(int id, Block block) {
		super(id);
		this.blockId = block.id;
	}

	@Override
	public boolean useOnBlock(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side) {
		if (world.getBlockId(x, y, z) == Block.SNOW.id) {
			side = 0;
		} else {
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
		}

		if (stack.count == 0) {
			return false;
		}

		if (world.canPlace(this.blockId, x, y, z, false, side)) {
			Block block = Block.BLOCKS[this.blockId];
			if (world.setBlock(x, y, z, this.blockId)) {
				Block.BLOCKS[this.blockId].onPlaced(world, x, y, z, side);
				Block.BLOCKS[this.blockId].onPlaced(world, x, y, z, user);
				world.playSound(x + 0.5F, y + 0.5F, z + 0.5F, block.soundGroup.getSound(), (block.soundGroup.getVolume() + 1.0F) / 2.0F, block.soundGroup.getPitch() * 0.8F);
				stack.count--;
			}
		}

		return true;
	}
}
