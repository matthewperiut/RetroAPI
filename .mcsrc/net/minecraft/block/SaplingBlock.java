package net.minecraft.block;

import java.util.Random;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.BirchTreeFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.LargeOakTreeFeature;
import net.minecraft.world.gen.feature.OakTreeFeature;
import net.minecraft.world.gen.feature.SpruceTreeFeature;

public class SaplingBlock extends PlantBlock {
	protected SaplingBlock(int i, int j) {
		super(i, j);
		float f = 0.4F;
		this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, f * 2.0F, 0.5F + f);
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (!world.isRemote) {
			super.onTick(world, x, y, z, random);
			if (world.getLightLevel(x, y + 1, z) >= 9 && random.nextInt(30) == 0) {
				int i = world.getBlockMeta(x, y, z);
				if ((i & 8) == 0) {
					world.setBlockMeta(x, y, z, i | 8);
				} else {
					this.generate(world, x, y, z, random);
				}
			}
		}
	}

	@Override
	public int getTexture(int side, int meta) {
		meta &= 3;
		if (meta == 1) {
			return 63;
		} else {
			return meta == 2 ? 79 : super.getTexture(side, meta);
		}
	}

	public void generate(World world, int x, int y, int z, Random random) {
		int i = world.getBlockMeta(x, y, z) & 3;
		world.setBlockWithoutNotifyingNeighbors(x, y, z, 0);
		Object object7 = null;
		if (i == 1) {
			object7 = new SpruceTreeFeature();
		} else if (i == 2) {
			object7 = new BirchTreeFeature();
		} else {
			object7 = new OakTreeFeature();
			if (random.nextInt(10) == 0) {
				object7 = new LargeOakTreeFeature();
			}
		}

		if (!((Feature)object7).generate(world, random, x, y, z)) {
			world.setBlockWithoutNotifyingNeighbors(x, y, z, this.id, i);
		}
	}

	@Override
	protected int getDroppedItemMeta(int blockMeta) {
		return blockMeta & 3;
	}
}
