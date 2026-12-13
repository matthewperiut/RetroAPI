package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;

public class SaplingBlockItem extends BlockItem {
	public SaplingBlockItem(int i) {
		super(i);
		this.setMaxDamage(0);
		this.setHasSubtypes(true);
	}

	@Override
	public int getPlacementMetadata(int meta) {
		return meta;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getTextureId(int damage) {
		return Block.SAPLING.getTexture(0, damage);
	}
}
