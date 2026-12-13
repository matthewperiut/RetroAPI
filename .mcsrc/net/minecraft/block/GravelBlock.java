package net.minecraft.block;

import java.util.Random;
import net.minecraft.item.Item;

public class GravelBlock extends SandBlock {
	public GravelBlock(int i, int j) {
		super(i, j);
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return random.nextInt(10) == 0 ? Item.FLINT.id : this.id;
	}
}
