package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.WoolBlock;

public class WoolBlockItem extends BlockItem {
	public WoolBlockItem(int i) {
		super(i);
		this.setMaxDamage(0);
		this.setHasSubtypes(true);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getTextureId(int damage) {
		return Block.WOOL.getTexture(2, WoolBlock.getBlockMeta(damage));
	}

	@Override
	public int getPlacementMetadata(int meta) {
		return meta;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public String getTranslationKey(ItemStack stack) {
		return super.getTranslationKey() + "." + DyeItem.names[WoolBlock.getBlockMeta(stack.getDamage())];
	}
}
