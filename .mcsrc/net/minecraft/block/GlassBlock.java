package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;

public class GlassBlock extends TranslucentBlock {
	public GlassBlock(int i, int j, Material material, boolean bl) {
		super(i, j, material, (boolean)bl);
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 0;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderLayer() {
		return 0;
	}
}
