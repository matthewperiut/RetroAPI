package net.minecraft.item;

import net.minecraft.block.Block;

public class ShovelItem extends ToolItem {
	private static Block[] shovelEffectiveBlocks = new Block[]{
		Block.GRASS_BLOCK, Block.DIRT, Block.SAND, Block.GRAVEL, Block.SNOW, Block.SNOW_BLOCK, Block.CLAY, Block.FARMLAND
	};

	public ShovelItem(int id, ToolMaterial toolMaterial) {
		super(id, 1, toolMaterial, shovelEffectiveBlocks);
	}

	@Override
	public boolean isSuitableFor(Block block) {
		return block == Block.SNOW ? true : block == Block.SNOW_BLOCK;
	}
}
