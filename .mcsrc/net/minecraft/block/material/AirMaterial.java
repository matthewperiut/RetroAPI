package net.minecraft.block.material;

import net.minecraft.block.MapColor;

public class AirMaterial extends Material {
	public AirMaterial(MapColor mapColor) {
		super(mapColor);
		this.setReplaceable();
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
