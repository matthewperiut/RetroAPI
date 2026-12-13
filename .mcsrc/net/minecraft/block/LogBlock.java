package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class LogBlock extends Block {
	protected LogBlock(int id) {
		super(id, Material.WOOD);
		this.textureId = 20;
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 1;
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Block.LOG.id;
	}

	@Override
	public void afterBreak(World world, PlayerEntity playerEntity, int x, int y, int z, int meta) {
		super.afterBreak(world, playerEntity, x, y, z, meta);
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		int i = 4;
		int j = i + 1;
		if (world.isRegionLoaded(x - j, y - j, z - j, x + j, y + j, z + j)) {
			for (int k = -i; k <= i; k++) {
				for (int l = -i; l <= i; l++) {
					for (int m = -i; m <= i; m++) {
						int n = world.getBlockId(x + k, y + l, z + m);
						if (n == Block.LEAVES.id) {
							int o = world.getBlockMeta(x + k, y + l, z + m);
							if ((o & 8) == 0) {
								world.setBlockMetaWithoutNotifyingNeighbors(x + k, y + l, z + m, o | 8);
							}
						}
					}
				}
			}
		}
	}

	@Override
	public int getTexture(int side, int meta) {
		if (side == 1) {
			return 21;
		} else if (side == 0) {
			return 21;
		} else if (meta == 1) {
			return 116;
		} else {
			return meta == 2 ? 117 : 20;
		}
	}

	@Override
	protected int getDroppedItemMeta(int blockMeta) {
		return blockMeta;
	}
}
