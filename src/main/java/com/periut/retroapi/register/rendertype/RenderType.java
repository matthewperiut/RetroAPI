package com.periut.retroapi.register.rendertype;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

/**
 * Registry for block render types using flattened identifiers.
 * <p>
 * Vanilla render types are pre-registered with their fixed numeric IDs.
 * Custom render types are assigned IDs starting after the last vanilla render type.
 * <p>
 * Usage:
 * <pre>
 * // Use a vanilla render type
 * block.renderType(RenderTypes.STAIRS); // resolves to 10
 *
 * // Register and use a custom render type
 * NamespacedIdentifier SLOPE = RenderType.register(
 *     NamespacedIdentifiers.from("mymod", "slope"),
 *     ctx -> {
 *         // custom rendering logic using ctx helpers
 *         return true;
 *     }
 * );
 * block.renderType(SLOPE);
 * </pre>
 *
 * @see RenderTypes for vanilla render type constants
 */
public final class RenderType {
	private static final Map<NamespacedIdentifier, Integer> idMap = new LinkedHashMap<>();
	private static final Map<Integer, CustomBlockRenderer> renderers = new LinkedHashMap<>();
	private static final Set<Integer> flatItems = new HashSet<>();
	private static final Map<Integer, Integer> itemTypes = new HashMap<>();
	private static int nextId = 19;

	static {
		idMap.put(RenderTypes.BLOCK, 0);
		idMap.put(RenderTypes.CROSS, 1);
		idMap.put(RenderTypes.TORCH, 2);
		idMap.put(RenderTypes.FIRE, 3);
		idMap.put(RenderTypes.LIQUID, 4);
		idMap.put(RenderTypes.REDSTONE_WIRE, 5);
		idMap.put(RenderTypes.PLANT, 6);
		idMap.put(RenderTypes.DOOR, 7);
		idMap.put(RenderTypes.LADDER, 8);
		idMap.put(RenderTypes.RAIL, 9);
		idMap.put(RenderTypes.STAIRS, 10);
		idMap.put(RenderTypes.FENCE, 11);
		idMap.put(RenderTypes.LEVER, 12);
		idMap.put(RenderTypes.CACTUS, 13);
		idMap.put(RenderTypes.BED, 14);
		idMap.put(RenderTypes.REPEATER, 15);
		idMap.put(RenderTypes.PISTON_BASE, 16);
		idMap.put(RenderTypes.PISTON_HEAD, 17);
		// Built-in custom render type: the JSON-model renderer. The id is registered on both
		// sides (so .renderType(RenderTypes.MODEL) resolves on a dedicated server); the
		// renderer itself attaches client-side via attach() in RetroAPIClient.
		idMap.put(RenderTypes.MODEL, 18);
	}

	private RenderType() {}

	/**
	 * Register a custom render type with a renderer implementation.
	 *
	 * @param id       unique identifier for the render type
	 * @param renderer the rendering implementation
	 * @return the identifier (for use with {@code RetroBlockAccess.renderType})
	 */
	public static NamespacedIdentifier register(NamespacedIdentifier id, CustomBlockRenderer renderer) {
		if (idMap.containsKey(id)) {
			throw new IllegalArgumentException("Render type already registered: " + id);
		}
		int numericId = nextId++;
		idMap.put(id, numericId);
		renderers.put(numericId, renderer);
		return id;
	}

	/**
	 * Attaches a renderer to an already-registered render type id. Used for built-in types
	 * whose ids exist on both sides but whose renderer is a client-only class (MODEL).
	 */
	public static void attach(NamespacedIdentifier id, CustomBlockRenderer renderer) {
		Integer numericId = idMap.get(id);
		if (numericId == null) {
			throw new IllegalArgumentException("Cannot attach renderer to unregistered render type: " + id);
		}
		renderers.put(numericId, renderer);
	}

	/**
	 * Resolve a render type identifier to its numeric ID.
	 * The result can be returned from {@code Block.getRenderType()}.
	 */
	public static int resolve(NamespacedIdentifier id) {
		Integer numericId = idMap.get(id);
		if (numericId == null) {
			throw new IllegalArgumentException("Unknown render type: " + id);
		}
		return numericId;
	}

	/**
	 * Declares that blocks of this render type are drawn as a FLAT SPRITE when they are an item, rather
	 * than as a little three-dimensional block.
	 *
	 * <p>Beta makes this choice in {@code BlockRenderManager.isSideLit}: cubes, slabs and a few others
	 * are drawn in 3D; a torch, a door or a ladder as the item sprite. Custom render types default to
	 * the 3D form.
	 *
	 * <p>Applies to the inventory slot, the player's hand and a dropped stack alike. The sprite comes
	 * from the item, so give the block's item a texture ({@code Item.setTextureId}, or
	 * {@code RetroTextures.addItemTexture} and track it); a block id at or above 256 is drawn from
	 * {@code /gui/items.png}, not the terrain sheet.
	 */
	public static void setFlatItem(NamespacedIdentifier id) {
		Integer numericId = idMap.get(id);
		if (numericId == null) {
			throw new IllegalArgumentException("Cannot set flat-item on unregistered render type: " + id);
		}
		flatItems.add(numericId);
	}

	/** {@link #register} plus {@link #setFlatItem}, for a type that is flat-in-inventory from the start. */
	public static NamespacedIdentifier registerFlatItem(NamespacedIdentifier id, CustomBlockRenderer renderer) {
		register(id, renderer);
		setFlatItem(id);
		return id;
	}

	/**
	 * Draws the item form of blocks of custom type {@code id} the way vanilla draws {@code asType} (for example
	 * {@link RenderTypes#FENCE}: posts and rails), instead of a cube. The world renderer is unchanged.
	 */
	public static void setItemRenderType(NamespacedIdentifier id, NamespacedIdentifier asType) {
		itemTypes.put(resolve(id), resolve(asType));
	}

	/** The render type the item form of {@code type} is drawn with: {@code type} unless remapped. */
	public static int itemType(int type) {
		Integer as = itemTypes.get(type);
		return as == null ? type : as;
	}

	/** True when this render type's item form is a flat sprite. Read by the {@code isSideLit} hook. */
	public static boolean isFlatItem(int numericId) {
		return flatItems.contains(numericId);
	}

	public static CustomBlockRenderer getRenderer(int numericId) {
		return renderers.get(numericId);
	}

	/** True for the types this registry handed out; other numbers belong to whoever draws them. */
	public static boolean isCustom(int numericId) {
		return numericId >= 18 && numericId < nextId;
	}
}
