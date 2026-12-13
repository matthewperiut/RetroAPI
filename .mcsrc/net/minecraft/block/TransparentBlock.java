package net.minecraft.block;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.world.BlockView;

public class TransparentBlock extends Block {
	protected boolean renderSides;

	protected TransparentBlock(int id, int textureId, Material material, boolean renderSides) {
		super(id, textureId, material);
		this.renderSides = (boolean)renderSides;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isSideVisible(BlockView blockView, int x, int y, int z, int side) {
		int i = blockView.getBlockId(x, y, z);
		return !this.renderSides && i == this.id ? false : super.isSideVisible(blockView, x, y, z, side);
	}
}
