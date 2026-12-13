package net.minecraft.item;

import net.minecraft.block.Block;

public class AxeItem extends ToolItem {
	private static Block[] axeEffectiveBlocks = new Block[]{Block.PLANKS, Block.BOOKSHELF, Block.LOG, Block.CHEST};

	public AxeItem(int id, ToolMaterial toolMaterial) {
		super(id, 3, toolMaterial, axeEffectiveBlocks);
	}
}
