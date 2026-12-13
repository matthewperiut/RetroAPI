package net.minecraft.block.material;

import net.minecraft.block.MapColor;

public class PassableMaterial extends Material {
	public PassableMaterial(MapColor mapColor) {
		super(mapColor);
	}

	@Override
	public boolean isSolid() {
		return false;
	}

	@Override
	public boolean blocksVision() {
		return false;
	}

	@Override
	public boolean blocksMovement() {
		return false;
	}
}
