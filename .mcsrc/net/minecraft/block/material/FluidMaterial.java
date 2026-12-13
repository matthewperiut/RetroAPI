package net.minecraft.block.material;

import net.minecraft.block.MapColor;

public class FluidMaterial extends Material {
	public FluidMaterial(MapColor mapColor) {
		super(mapColor);
		this.setReplaceable();
		this.setDestroyPistonBehavior();
	}

	@Override
	public boolean isFluid() {
		return true;
	}

	@Override
	public boolean blocksMovement() {
		return false;
	}

	@Override
	public boolean isSolid() {
		return false;
	}
}
