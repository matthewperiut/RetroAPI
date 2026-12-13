package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.client.color.world.GrassColors;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class GrassBlock extends Block {
	protected GrassBlock(int id) {
		super(id, Material.SOLID_ORGANIC);
		this.textureId = 3;
		this.setTickRandomly(true);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getTextureId(BlockView blockView, int x, int y, int z, int side) {
		if (side == 1) {
			return 0;
		}

		if (side == 0) {
			return 2;
		}

		Material material = blockView.getMaterial(x, y + 1, z);
		return material != Material.SNOW_LAYER && material != Material.SNOW_BLOCK ? 3 : 68;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getColorMultiplier(BlockView blockView, int x, int y, int z) {
		blockView.getBiomeSource().getBiomesInArea(x, z, 1, 1);
		double d = blockView.getBiomeSource().temperatureMap[0];
		double e = blockView.getBiomeSource().downfallMap[0];
		return GrassColors.getColor(d, e);
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (!world.isRemote) {
			if (world.getLightLevel(x, y + 1, z) < 4 && Block.BLOCKS_LIGHT_OPACITY[world.getBlockId(x, y + 1, z)] > 2) {
				if (random.nextInt(4) != 0) {
					return;
				}

				world.setBlock(x, y, z, Block.DIRT.id);
			} else if (world.getLightLevel(x, y + 1, z) >= 9) {
				int i = x + random.nextInt(3) - 1;
				int j = y + random.nextInt(5) - 3;
				int k = z + random.nextInt(3) - 1;
				int l = world.getBlockId(i, j + 1, k);
				if (world.getBlockId(i, j, k) == Block.DIRT.id && world.getLightLevel(i, j + 1, k) >= 4 && Block.BLOCKS_LIGHT_OPACITY[l] <= 2) {
					world.setBlock(i, j, k, Block.GRASS_BLOCK.id);
				}
			}
		}
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Block.DIRT.getDroppedItemId(0, random);
	}
}
