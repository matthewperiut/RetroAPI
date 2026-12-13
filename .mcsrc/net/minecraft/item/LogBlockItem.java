package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;

public class LogBlockItem extends BlockItem {
	public LogBlockItem(int i) {
		super(i);
		this.setMaxDamage(0);
		this.setHasSubtypes(true);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getTextureId(int damage) {
		return Block.LOG.getTexture(2, damage);
	}

	@Override
	public int getPlacementMetadata(int meta) {
		return meta;
	}
}
