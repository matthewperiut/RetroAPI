package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;

public class GlowstoneBlock extends Block {
	public GlowstoneBlock(int i, int j, Material material) {
		super(i, j, material);
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 2 + random.nextInt(3);
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Item.GLOWSTONE_DUST.id;
	}
}
