package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class BlockItem extends Item {
	public int blockId;

	public BlockItem(int i) {
		super(i);
		this.blockId = i + 256;
		this.setTextureId(Block.BLOCKS[i + 256].getTexture(2));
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

		if (y == 127 && Block.BLOCKS[this.blockId].material.isSolid()) {
			return false;
		}

		if (world.canPlace(this.blockId, x, y, z, false, side)) {
			Block block = Block.BLOCKS[this.blockId];
			if (world.setBlock(x, y, z, this.blockId, this.getPlacementMetadata(stack.getDamage()))) {
				Block.BLOCKS[this.blockId].onPlaced(world, x, y, z, side);
				Block.BLOCKS[this.blockId].onPlaced(world, x, y, z, user);
				world.playSound(x + 0.5F, y + 0.5F, z + 0.5F, block.soundGroup.getSound(), (block.soundGroup.getVolume() + 1.0F) / 2.0F, block.soundGroup.getPitch() * 0.8F);
				stack.count--;
			}

			return true;
		} else {
			return false;
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public String getTranslationKey(ItemStack stack) {
		return Block.BLOCKS[this.blockId].getTranslationKey();
	}

	@Override
	public String getTranslationKey() {
		return Block.BLOCKS[this.blockId].getTranslationKey();
	}
}
