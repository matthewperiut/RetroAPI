package com.periut.retroapi.client.render;

import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.item.ItemStack;

/**
 * Draws an item as a custom 3D model instead of its flat sprite: beta's answer to Forge's
 * {@code IItemRenderer}. Register one per item from the {@code retroapi-client} entrypoint with
 * {@link RetroItemRenderers#register}.
 *
 * <p>{@link #render} is called in BLOCK-ITEM space for every context: a unit cube centred on the
 * origin ({@code -0.5..0.5} on each axis), exactly where beta draws a 3D block item with
 * {@code BlockRenderManager.render(block, meta, brightness)}. The terrain atlas is bound, the GL
 * colour is already set to the item's tint times the light level, and RetroAPI has applied the
 * context's transform (GUI isometric view, dropped-item spin and bob, hand position). The renderer
 * only draws, typically with {@link RetroItemRenderers#renderFaces} or the tessellator; it must
 * leave the matrix stack as it found it.
 */
@FunctionalInterface
public interface RetroItemRenderer {

	/** Where the item is being drawn (Forge's ItemRenderType, with EQUIPPED split in two). */
	enum Context {
		/** Inventory slot, hotbar, cursor stack, achievement icon. */
		GUI,
		/** Held by the local player, first-person view. Same frame as a held block. */
		FIRST_PERSON,
		/**
		 * Held by an entity seen from outside (players in third person, other players, mobs).
		 * The caller set up its flat-item hand transform, so the model is centred on where the
		 * sprite would have been and scaled down to the sprite's size.
		 */
		THIRD_PERSON,
		/** A dropped item entity. Drawn once per copy, like a stacked block drop. */
		ENTITY
	}

	void render(Context context, ItemStack stack, BlockRenderManager blocks);

	/**
	 * Whether to take over this context. Returning false leaves that context to vanilla (the flat
	 * sprite), like Forge's {@code handleRenderType}.
	 */
	default boolean handles(Context context, ItemStack stack) {
		return true;
	}
}
