package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;

public class StillLiquidBlock extends LiquidBlock {
	protected StillLiquidBlock(int i, Material material) {
		super(i, material);
		this.setTickRandomly(false);
		if (material == Material.LAVA) {
			this.setTickRandomly(true);
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		super.neighborUpdate(world, x, y, z, id);
		if (world.getBlockId(x, y, z) == this.id) {
			this.convertToFlowing(world, x, y, z);
		}
	}

	private void convertToFlowing(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z);
		world.pauseTicking = true;
		world.setBlockWithoutNotifyingNeighbors(x, y, z, this.id - 1, i);
		world.setBlocksDirty(x, y, z, x, y, z);
		world.scheduleBlockUpdate(x, y, z, this.id - 1, this.getTickRate());
		world.pauseTicking = false;
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (this.material == Material.LAVA) {
			int i = random.nextInt(3);

			for (int j = 0; j < i; j++) {
				x += random.nextInt(3) - 1;
				y++;
				z += random.nextInt(3) - 1;
				int k = world.getBlockId(x, y, z);
				if (k == 0) {
					if (this.isFlammable(world, x - 1, y, z)
						|| this.isFlammable(world, x + 1, y, z)
						|| this.isFlammable(world, x, y, z - 1)
						|| this.isFlammable(world, x, y, z + 1)
						|| this.isFlammable(world, x, y - 1, z)
						|| this.isFlammable(world, x, y + 1, z)) {
						world.setBlock(x, y, z, Block.FIRE.id);
						return;
					}
				} else if (Block.BLOCKS[k].material.blocksMovement()) {
					return;
				}
			}
		}
	}

	private boolean isFlammable(World world, int x, int y, int z) {
		return world.getMaterial(x, y, z).isBurnable();
	}
}
