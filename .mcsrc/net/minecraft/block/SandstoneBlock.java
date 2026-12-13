package net.minecraft.block;

import net.minecraft.block.material.Material;

public class SandstoneBlock extends Block {
	public SandstoneBlock(int id) {
		super(id, 192, Material.STONE);
	}

	@Override
	public int getTexture(int side) {
		if (side == 1) {
			return this.textureId - 16;
		} else {
			return side == 0 ? this.textureId + 16 : this.textureId;
		}
	}
}
