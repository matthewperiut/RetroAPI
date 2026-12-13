package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.PlantBlock;
import net.minecraft.world.World;

public class DeadBushPatchFeature extends Feature {
	private int deadBushBlockId;

	public DeadBushPatchFeature(int deadBushBlockId) {
		this.deadBushBlockId = deadBushBlockId;
	}

	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		int i = 0;

		while (((i = world.getBlockId(x, y, z)) == 0 || i == Block.LEAVES.id) && y > 0) {
			y--;
		}

		for (int j = 0; j < 4; j++) {
			int k = x + random.nextInt(8) - random.nextInt(8);
			int l = y + random.nextInt(4) - random.nextInt(4);
			int m = z + random.nextInt(8) - random.nextInt(8);
			if (world.isAir(k, l, m) && ((PlantBlock)Block.BLOCKS[this.deadBushBlockId]).canGrow(world, k, l, m)) {
				world.setBlockWithoutNotifyingNeighbors(k, l, m, this.deadBushBlockId);
			}
		}

		return true;
	}
}
