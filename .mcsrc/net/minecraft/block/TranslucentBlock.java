package net.minecraft.block;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.world.BlockView;

public class TranslucentBlock extends Block {
	private boolean transparent;

	protected TranslucentBlock(int id, int textureId, Material material, boolean transparent) {
		super(id, textureId, material);
		this.transparent = (boolean)transparent;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isSideVisible(BlockView blockView, int x, int y, int z, int side) {
		int i = blockView.getBlockId(x, y, z);
		return !this.transparent && i == this.id ? false : super.isSideVisible(blockView, x, y, z, side);
	}
}
