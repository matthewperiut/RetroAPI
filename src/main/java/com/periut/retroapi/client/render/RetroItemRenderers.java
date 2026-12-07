package com.periut.retroapi.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Per-item custom renderers ({@link RetroItemRenderer}). Register from the {@code retroapi-client}
 * entrypoint:
 *
 * <pre>
 * RetroItemRenderers.register(myPipeItem, (context, stack, blocks) -&gt; {
 *     myBlock.setBoundingBox(0.25F, 0.0F, 0.25F, 0.75F, 1.0F, 0.75F);
 *     RetroItemRenderers.renderFaces(blocks, myBlock, mySprite);
 *     myBlock.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
 * });
 * </pre>
 *
 * Drawn by {@code CustomItemRenderMixin} (GUI, dropped) and {@code CustomHeldItemMixin} (in hand).
 */
@Environment(EnvType.CLIENT)
public final class RetroItemRenderers {

	private static final Map<Item, RetroItemRenderer> RENDERERS = new IdentityHashMap<>();

	private RetroItemRenderers() {
	}

	/** Replaces any renderer already registered for {@code item}. */
	public static void register(Item item, RetroItemRenderer renderer) {
		if (item == null || renderer == null) {
			throw new IllegalArgumentException("RetroItemRenderers.register: item and renderer must be non-null");
		}
		RENDERERS.put(item, renderer);
	}

	/** The renderer that takes over {@code context} for this stack, or null to draw it the vanilla way. */
	public static RetroItemRenderer get(ItemStack stack, RetroItemRenderer.Context context) {
		if (stack == null || RENDERERS.isEmpty()) {
			return null;
		}
		Item item = stack.getItem();
		RetroItemRenderer renderer = item == null ? null : RENDERERS.get(item);
		return renderer != null && renderer.handles(context, stack) ? renderer : null;
	}

	/**
	 * Draws the six faces of {@code block}'s current bounding box with one terrain sprite, in
	 * block-item space (the box's 0..1 coordinates shifted to be centred on the origin). This is
	 * beta's own standard-cube item draw, so it lights and tints like any block item.
	 */
	public static void renderFaces(BlockRenderManager blocks, Block block, int sprite) {
		renderFaces(blocks, block, sprite, sprite, sprite, sprite, sprite, sprite);
	}

	/** {@link #renderFaces(BlockRenderManager, Block, int)} with a sprite per side (0 down, 1 up, 2..5 sides, vanilla order). */
	public static void renderFaces(BlockRenderManager blocks, Block block,
			int down, int up, int east, int west, int north, int south) {
		Tessellator t = Tessellator.INSTANCE;
		t.startQuads();
		t.normal(0.0F, -1.0F, 0.0F);
		blocks.renderBottomFace(block, -0.5, -0.5, -0.5, down);
		t.draw();
		t.startQuads();
		t.normal(0.0F, 1.0F, 0.0F);
		blocks.renderTopFace(block, -0.5, -0.5, -0.5, up);
		t.draw();
		t.startQuads();
		t.normal(0.0F, 0.0F, -1.0F);
		blocks.renderEastFace(block, -0.5, -0.5, -0.5, east);
		t.draw();
		t.startQuads();
		t.normal(0.0F, 0.0F, 1.0F);
		blocks.renderWestFace(block, -0.5, -0.5, -0.5, west);
		t.draw();
		t.startQuads();
		t.normal(-1.0F, 0.0F, 0.0F);
		blocks.renderNorthFace(block, -0.5, -0.5, -0.5, north);
		t.draw();
		t.startQuads();
		t.normal(1.0F, 0.0F, 0.0F);
		blocks.renderSouthFace(block, -0.5, -0.5, -0.5, south);
		t.draw();
	}
}
