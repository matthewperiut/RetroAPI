package net.minecraft.item;

public class PistonBlockItem extends BlockItem {
	public PistonBlockItem(int i) {
		super(i);
	}

	@Override
	public int getPlacementMetadata(int meta) {
		return 7;
	}
}
