package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.color.world.GrassColors;
import net.minecraft.item.Item;
import net.minecraft.world.BlockView;

public class TallPlantBlock extends PlantBlock {
	protected TallPlantBlock(int i, int j) {
		super(i, j);
		float f = 0.4F;
		this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, 0.8F, 0.5F + f);
	}

	@Override
	public int getTexture(int side, int meta) {
		if (meta == 1) {
			return this.textureId;
		} else if (meta == 2) {
			return this.textureId + 16 + 1;
		} else {
			return meta == 0 ? this.textureId + 16 : this.textureId;
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getColorMultiplier(BlockView blockView, int x, int y, int z) {
		int i = blockView.getBlockMeta(x, y, z);
		if (i == 0) {
			return 16777215;
		}

		long l = x * 3129871 + z * 6129781 + y;
		l = l * l * 42317861L + l * 11L;
		x = (int)(x + (l >> 14 & 31L));
		y = (int)(y + (l >> 19 & 31L));
		z = (int)(z + (l >> 24 & 31L));
		blockView.getBiomeSource().getBiomesInArea(x, z, 1, 1);
		double d = blockView.getBiomeSource().temperatureMap[0];
		double e = blockView.getBiomeSource().downfallMap[0];
		return GrassColors.getColor(d, e);
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return random.nextInt(8) == 0 ? Item.SEEDS.id : -1;
	}
}
