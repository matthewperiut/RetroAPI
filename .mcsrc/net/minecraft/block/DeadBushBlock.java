package net.minecraft.block;

import java.util.Random;

public class DeadBushBlock extends PlantBlock {
	protected DeadBushBlock(int i, int j) {
		super(i, j);
		float f = 0.4F;
		this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, 0.8F, 0.5F + f);
	}

	@Override
	protected boolean canPlantOnTop(int id) {
		return id == Block.SAND.id;
	}

	@Override
	public int getTexture(int side, int meta) {
		return this.textureId;
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return -1;
	}
}
