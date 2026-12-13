package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.color.world.FoliageColors;

public class LeavesBlockItem extends BlockItem {
	public LeavesBlockItem(int i) {
		super(i);
		this.setMaxDamage(0);
		this.setHasSubtypes(true);
	}

	@Override
	public int getPlacementMetadata(int meta) {
		return meta | 8;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getTextureId(int damage) {
		return Block.LEAVES.getTexture(0, damage);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getColorMultiplier(int color) {
		if ((color & 1) == 1) {
			return FoliageColors.getSpruceColor();
		} else {
			return (color & 2) == 2 ? FoliageColors.getBirchColor() : FoliageColors.getDefaultColor();
		}
	}
}
