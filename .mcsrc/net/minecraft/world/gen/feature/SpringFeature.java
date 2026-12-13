package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;

public class SpringFeature extends Feature {
	private int liquidBlockId;

	public SpringFeature(int liquidBlockId) {
		this.liquidBlockId = liquidBlockId;
	}

	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		if (world.getBlockId(x, y + 1, z) != Block.STONE.id) {
			return false;
		}

		if (world.getBlockId(x, y - 1, z) != Block.STONE.id) {
			return false;
		}

		if (world.getBlockId(x, y, z) != 0 && world.getBlockId(x, y, z) != Block.STONE.id) {
			return false;
		}

		int i = 0;
		if (world.getBlockId(x - 1, y, z) == Block.STONE.id) {
			i++;
		}

		if (world.getBlockId(x + 1, y, z) == Block.STONE.id) {
			i++;
		}

		if (world.getBlockId(x, y, z - 1) == Block.STONE.id) {
			i++;
		}

		if (world.getBlockId(x, y, z + 1) == Block.STONE.id) {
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

		if (i == 3 && j == 1) {
			world.setBlock(x, y, z, this.liquidBlockId);
			world.instantBlockUpdateEnabled = true;
			Block.BLOCKS[this.liquidBlockId].onTick(world, x, y, z, random);
			world.instantBlockUpdateEnabled = false;
		}

		return true;
	}
}
