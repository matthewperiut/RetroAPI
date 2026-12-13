package net.minecraft.block;

import net.minecraft.block.material.Material;

public class WoolBlock extends Block {
	public WoolBlock() {
		super(35, 64, Material.WOOL);
	}

	@Override
	public int getTexture(int side, int meta) {
		if (meta == 0) {
			return this.textureId;
		}

		meta = ~(meta & 15);
		return 113 + ((meta & 8) >> 3) + (meta & 7) * 16;
	}

	@Override
	protected int getDroppedItemMeta(int blockMeta) {
		return blockMeta;
	}

	public static int getBlockMeta(int itemMeta) {
		return ~itemMeta & 15;
	}

	public static int getItemMeta(int blockMeta) {
		return ~blockMeta & 15;
	}
}
