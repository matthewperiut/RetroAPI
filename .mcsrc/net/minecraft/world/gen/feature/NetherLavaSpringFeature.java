package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;

public class NetherLavaSpringFeature extends Feature {
	private int lavaBlockId;

	public NetherLavaSpringFeature(int lavaBlockId) {
		this.lavaBlockId = lavaBlockId;
	}

	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		if (world.getBlockId(x, y + 1, z) != Block.NETHERRACK.id) {
			return false;
		}

		if (world.getBlockId(x, y, z) != 0 && world.getBlockId(x, y, z) != Block.NETHERRACK.id) {
			return false;
		}

		int i = 0;
		if (world.getBlockId(x - 1, y, z) == Block.NETHERRACK.id) {
			i++;
		}

		if (world.getBlockId(x + 1, y, z) == Block.NETHERRACK.id) {
			i++;
		}

		if (world.getBlockId(x, y, z - 1) == Block.NETHERRACK.id) {
			i++;
		}

		if (world.getBlockId(x, y, z + 1) == Block.NETHERRACK.id) {
			i++;
		}

		if (world.getBlockId(x, y - 1, z) == Block.NETHERRACK.id) {
			i++;
		}

		int j = 0;
		if (world.isAir(x - 1, y, z)) {
			j++;
		}

		if (world.isAir(x + 1, y, z)) {
			j++;
		}

		if (world.isAir(x, y, z - 1)) {
			j++;
		}

		if (world.isAir(x, y, z + 1)) {
			j++;
		}

		if (world.isAir(x, y - 1, z)) {
			j++;
		}

		if (i == 4 && j == 1) {
			world.setBlock(x, y, z, this.lavaBlockId);
			world.instantBlockUpdateEnabled = true;
			Block.BLOCKS[this.lavaBlockId].onTick(world, x, y, z, random);
			world.instantBlockUpdateEnabled = false;
		}

		return true;
	}
}
