package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;

public class BookshelfBlock extends Block {
	public BookshelfBlock(int id, int textureId) {
		super(id, textureId, Material.WOOD);
	}

	@Override
	public int getTexture(int side) {
		return side <= 1 ? 4 : this.textureId;
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 0;
	}
}
