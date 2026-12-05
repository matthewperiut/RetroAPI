package com.periut.retrotweaks.feature.render;

import com.periut.retrotweaks.config.ConfigManager;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

/**
 * The colour a block drawn as a flat item sprite should be multiplied by.
 *
 * <p>Vanilla asks {@link Block#getColor(int)} only in {@code BlockRenderManager.render(Block, int,
 * float)}, the path a full cube takes. Crossed sprites like tall grass and ferns (render type 1) are
 * drawn as a flat texture by code that never asks, so a greyscale grass sprite stays grey as an item.
 *
 * <p>Three renderers have that flaw - the inventory icon, the item in hand and the dropped entity -
 * so the question lives here once. White is reported as "no tint" so a caller can skip the work.
 */
@Environment(EnvType.CLIENT)
public final class ItemTint {

	private ItemTint() {}

	/** Sentinel for "this needs no tint". Chosen because a colour is always a positive 24-bit value. */
	public static final int NONE = -1;

	public static int of(ItemStack stack) {
		return stack == null ? NONE : of(stack.itemId, stack.getDamage());
	}

	public static int of(int itemId, int meta) {
		// The player's CHOSEN value, not the effective Config field: the option is suppressed under
		// UniTweaks, but its grassblockitemfix only covers the 3D inventory block render, not the
		// three flat-sprite renderers asking here. Same reasoning as StationApiItemColors.
		if (!ConfigManager.chosenBoolean("bugfixes.grassBlockItemFix", true)) return NONE;
		if (itemId < 0 || itemId >= Block.BLOCKS.length) return NONE;
		Block block = Block.BLOCKS[itemId];
		if (block == null) return NONE;
		int color = block.getColor(meta);
		return color == 0xFFFFFF ? NONE : color;
	}

	public static float red(int color) {
		return (color >> 16 & 255) / 255.0F;
	}

	public static float green(int color) {
		return (color >> 8 & 255) / 255.0F;
	}

	public static float blue(int color) {
		return (color & 255) / 255.0F;
	}
}
