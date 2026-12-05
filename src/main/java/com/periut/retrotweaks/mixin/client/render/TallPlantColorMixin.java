package com.periut.retrotweaks.mixin.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.client.color.world.GrassColors;

import org.spongepowered.asm.mixin.Mixin;
import com.periut.retrotweaks.config.ConfigManager;

/**
 * Gives tall grass and ferns their green back when they are drawn outside the world.
 *
 * <p>A block has two colours in b1.7.3: {@code getColorMultiplier(BlockView, x, y, z)} is the biome
 * tint and needs a world; {@link Block#getColor(int)} is used when a block is drawn as an item.
 * {@code TallPlantBlock} overrides only the first, so the greyscale sprite comes out grey.
 *
 * <p>Meta 0 (the dead shrub, meant to be brown) is left alone, matching
 * {@code getColorMultiplier}. Telling the variants apart relies on
 * {@code TallPlantBlockMixin.getDroppedItemMeta} keeping the variant on the item.
 *
 * <p>{@link GrassColors} is asked rather than a baked-in constant, so a resource pack's
 * {@code grasscolor.png} tints the item as it tints the world.
 *
 * <p>Separate from the common {@code mixin.block.TallPlantBlockMixin} (same target) because this
 * needs a client-only colour map; it is in the {@code client} list of
 * {@code retrotweaks.mixins.json}.
 */
@Environment(EnvType.CLIENT)
@Mixin(TallPlantBlock.class)
public abstract class TallPlantColorMixin extends PlantBlock {

	protected TallPlantColorMixin(int id, int textureId) {
		super(id, textureId);
	}

	@Override
	public int getColor(int meta) {
		// The player's CHOSEN value, not the effective Config field: the option is suppressed when
		// UniTweaks is installed, but UniTweaks' grassblockitemfix never touches TallPlantBlock or
		// getColor, and ItemTint funnels through this - so answering white here would leave short
		// grass and ferns grey everywhere (icons, hand, dropped, pickup animation).
		if (!ConfigManager.chosenBoolean("bugfixes.grassBlockItemFix", true)
				|| meta == 0) {
			return super.getColor(meta);
		}
		return GrassColors.getColor(0.5, 1.0);
	}
}
