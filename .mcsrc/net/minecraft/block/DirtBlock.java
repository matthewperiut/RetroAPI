package net.minecraft.block;

import net.minecraft.block.material.Material;

public class DirtBlock extends Block {
	protected DirtBlock(int id, int textureId) {
		super(id, textureId, Material.SOIL);
	}
}
