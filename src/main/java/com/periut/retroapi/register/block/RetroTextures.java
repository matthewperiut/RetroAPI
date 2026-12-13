package com.periut.retroapi.register.block;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import com.periut.retroapi.compat.StationBridges;
import net.minecraft.block.Block;
import net.minecraft.item.Item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.client.texture.AnimationMetadata;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Texture registration API for RetroAPI.
 * Register textures by identifier and get {@link RetroTexture} objects whose .id
 * is updated when the atlas resolves.
 * <p>
 * When StationAPI is present, textures are resolved during TextureRegisterEvent.
 * When absent, textures are composited into the vanilla atlas at the allocated slots.
 * <p>
 * Texture files: assets/{namespace}/textures/block/{path}.png
 * and assets/{namespace}/textures/item/{path}.png
 */
public class RetroTextures {
	private static final List<RetroTexture> terrainTextures = new ArrayList<>();
	private static final List<RetroTexture> itemTextures = new ArrayList<>();
	private static int nextTerrainSlot = 256;
	private static int nextItemSlot = 256;

	// Queued block/item updates for StationAPI resolution
	private static final List<BlockEntry> trackedBlocks = new ArrayList<>();
	private static final List<ItemEntry> trackedItems = new ArrayList<>();

	/**
	 * Register a block/terrain texture.
	 * The returned RetroTexture's .id is updated when the atlas resolves.
	 */
	public static RetroTexture addBlockTexture(NamespacedIdentifier id) {
		while (reservedTerrainSlots.contains(nextTerrainSlot)) {
			nextTerrainSlot++;
		}
		int slot = nextTerrainSlot++;
		RetroTexture tex = new RetroTexture(id, slot);
		terrainTextures.add(tex);
		if (terrainStitched) {
			onLateRegistration("terrain", tex);
		}
		return tex;
	}

	// --- flowing liquid sprites (2x2 atlas blocks) -------------------------------------------------

	/** Terrain slots held by a flowing-liquid sprite's lower row; plain sprites skip them. */
	private static final Set<Integer> reservedTerrainSlots = new HashSet<>();
	private static final Set<RetroTexture> flowingLiquidTextures = new HashSet<>();

	/**
	 * Registers the FLOWING texture of a liquid: the sprite a {@code LiquidBlock} returns for its sides
	 * (vanilla: still sprite + 1), at {@code assets/{namespace}/textures/block/{path}.png}.
	 *
	 * <p>Vanilla's liquid renderer does not stay inside one sprite for a flowing surface: it rotates a
	 * 16px window centred on the bottom-right corner of the returned sprite, so it samples the 2x2 block
	 * {@code N, N+1, N+16, N+17} (water and lava animate all four with {@code DynamicTexture.replicate = 2}).
	 * A sprite from {@link #addBlockTexture} has unrelated sprites in those neighbouring slots, so a modded
	 * liquid shows other blocks' textures on its slopes. This allocates a 2x2-aligned block instead (never
	 * in the last atlas column), and the atlas compositor copies the image (or each frame of an animated
	 * strip / {@code .png.mcmeta}) into all four slots. A code animation should use
	 * {@code DynamicTexture.sprite = tex.id} with {@code replicate = 2}, exactly like vanilla's
	 * {@code FlowingWaterSprite}. The still sprite needs nothing special ({@link #addBlockTexture}).
	 *
	 * <p>Not honoured under StationAPI, whose atlas places sprites itself.
	 */
	public static RetroTexture addFlowingLiquidTexture(NamespacedIdentifier id) {
		while (nextTerrainSlot % 16 == 15 || reservedTerrainSlots.contains(nextTerrainSlot)
			|| reservedTerrainSlots.contains(nextTerrainSlot + 1)) {
			nextTerrainSlot++;
		}
		int slot = nextTerrainSlot;
		nextTerrainSlot += 2;
		reservedTerrainSlots.add(slot + 16);
		reservedTerrainSlots.add(slot + 17);
		RetroTexture tex = new RetroTexture(id, slot);
		terrainTextures.add(tex);
		flowingLiquidTextures.add(tex);
		if (terrainStitched) {
			onLateRegistration("terrain", tex);
		}
		return tex;
	}

	/** Whether a terrain texture is a 2x2 flowing-liquid sprite ({@link #addFlowingLiquidTexture}). Read by the atlas compositor. */
	public static boolean isFlowingLiquidTexture(RetroTexture tex) {
		return flowingLiquidTextures.contains(tex);
	}

	/**
	 * Register an item texture.
	 * The returned RetroTexture's .id is updated when the atlas resolves.
	 */
	public static RetroTexture addItemTexture(NamespacedIdentifier id) {
		int slot = nextItemSlot++;
		RetroTexture tex = new RetroTexture(id, slot);
		itemTextures.add(tex);
		if (itemStitched) {
			onLateRegistration("item", tex);
		}
		return tex;
	}

	// --- textures registered after the atlas was built -------------------------------------------

	private static volatile boolean terrainStitched;
	private static volatile boolean itemStitched;
	private static volatile boolean lateRegistrationPending;
	private static final Set<String> lateWarned = java.util.Collections.synchronizedSet(new HashSet<>());

	/**
	 * Internal, called by the atlas compositor: the terrain or item atlas has been built, so from now on a
	 * new sprite has a slot but no pixels until the atlas is composited again.
	 */
	public static void markStitched(boolean terrain) {
		if (terrain) {
			terrainStitched = true;
		} else {
			itemStitched = true;
		}
	}

	/**
	 * Internal: whether a sprite was registered after its atlas was built since the last call. The client
	 * re-composites the atlases when this returns true, so a late sprite shows up instead of an empty slot.
	 */
	public static boolean consumeLateRegistration() {
		if (!lateRegistrationPending) {
			return false;
		}
		lateRegistrationPending = false;
		return true;
	}

	private static void onLateRegistration(String atlas, RetroTexture tex) {
		lateRegistrationPending = true;
		String key = atlas + ":" + tex.getIdentifier();
		if (lateWarned.add(key)) {
			RetroAPI.LOGGER.warn("{} texture {} (slot {}) was registered after the {} atlas was built, from {}. "
				+ "RetroAPI will rebuild the atlas so it is not blank, but register textures in initRetro() "
				+ "(or a block/item constructor) to avoid the rebuild.",
				atlas, tex.getIdentifier(), tex.id, atlas, callerOutsideRetroApi());
		}
	}

	/** The first stack frame outside RetroAPI: the mod code that asked for the sprite. */
	private static String callerOutsideRetroApi() {
		for (StackTraceElement frame : new Throwable().getStackTrace()) {
			String cls = frame.getClassName();
			if (!cls.startsWith("com.periut.retroapi.") && !cls.startsWith("java.")) {
				return cls + "." + frame.getMethodName() + ":" + frame.getLineNumber();
			}
		}
		return "unknown";
	}

	/**
	 * The item texture for an id, registering it only if it is not registered yet.
	 *
	 * <p>{@link #addItemTexture} allocates a NEW atlas slot every call. Use this whenever the caller
	 * does not <em>own</em> the texture, e.g. a layer that tints a sprite someone else registered.
	 * Safe on either side and at any time; repeat calls return the identical handle.
	 */
	public static RetroTexture getOrAddItemTexture(NamespacedIdentifier id) {
		RetroTexture existing = findByIdentifier(itemTextures, id);
		return existing != null ? existing : addItemTexture(id);
	}

	/** {@link #getOrAddItemTexture} for a block/terrain sprite. */
	public static RetroTexture getOrAddBlockTexture(NamespacedIdentifier id) {
		RetroTexture existing = findByIdentifier(terrainTextures, id);
		return existing != null ? existing : addBlockTexture(id);
	}

	/** The block/terrain sprite registered under an id, or null; never registers one. */
	public static RetroTexture findBlockTexture(NamespacedIdentifier id) {
		return findByIdentifier(terrainTextures, id);
	}

	/**
	 * Internal, for the atlas compositor's own suppliers (connected-texture tiles): registers a terrain sprite
	 * while the atlas is being composited, before its sprites are drawn, so it is drawn in that composite and
	 * is not a "late" registration.
	 */
	public static RetroTexture addBlockTextureForAtlas(NamespacedIdentifier id) {
		while (reservedTerrainSlots.contains(nextTerrainSlot)) {
			nextTerrainSlot++;
		}
		RetroTexture tex = new RetroTexture(id, nextTerrainSlot++);
		terrainTextures.add(tex);
		return tex;
	}

	private static RetroTexture findByIdentifier(List<RetroTexture> pool, NamespacedIdentifier id) {
		if (id == null) {
			return null;
		}
		for (int i = 0; i < pool.size(); i++) {
			RetroTexture tex = pool.get(i);
			if (id.equals(tex.getIdentifier())) {
				return tex;
			}
		}
		return null;
	}

	/**
	 * Registers an animated block texture from code, equivalent to a {@code .png.mcmeta}
	 * with a uniform {@code frametime}. The PNG at
	 * {@code assets/{namespace}/textures/block/{path}.png} holds square frames stacked
	 * vertically (height = frameCount * width), advancing every {@code ticksPerFrame} ticks.
	 *
	 * <p>Data-driven alternative: register with plain {@link #addBlockTexture} (or
	 * {@code .texture(id)}) and put a standard {@code .png.mcmeta} next to the PNG; it is
	 * detected automatically, supports per-frame times and interpolation, and also animates
	 * under StationAPI (whose atlas honors mcmeta natively).</p>
	 *
	 * @param frameCount informational; the actual count comes from the PNG dimensions
	 */
	public static RetroTexture addAnimatedBlockTexture(NamespacedIdentifier id, int frameCount, int ticksPerFrame) {
		RetroTexture tex = addBlockTexture(id);
		codeAnimations.put(tex, AnimationMetadata.uniform(ticksPerFrame));
		return tex;
	}

	/**
	 * Registers an animated item texture from code. Same contract as
	 * {@link #addAnimatedBlockTexture}, against {@code textures/item/{path}.png}.
	 */
	public static RetroTexture addAnimatedItemTexture(NamespacedIdentifier id, int frameCount, int ticksPerFrame) {
		RetroTexture tex = addItemTexture(id);
		codeAnimations.put(tex, AnimationMetadata.uniform(ticksPerFrame));
		return tex;
	}

	/**
	 * A handle for an EXISTING atlas sprite (a vanilla texture): not composited, not
	 * tracked, just an id carrier so model faces can reference vanilla textures by name
	 * ({@code minecraft:block/cobblestone}) without anyone re-shipping the PNG.
	 */
	public static RetroTexture vanillaTexture(NamespacedIdentifier id, int sprite) {
		return new RetroTexture(id, sprite);
	}

	private static final Map<RetroTexture, AnimationMetadata>
		codeAnimations = new HashMap<>();

	/** Internal: the code-driven animation for a texture, or null. Read by AtlasExpander. */
	public static AnimationMetadata getCodeAnimation(RetroTexture tex) {
		return codeAnimations.get(tex);
	}

	/**
	 * Track a block for sprite update during StationAPI resolution.
	 * After resolution, block.sprite is set to the RetroTexture's resolved id.
	 */
	public static void trackBlock(Block block, RetroTexture texture) {
		trackedBlocks.add(new BlockEntry(block, texture));
	}

	/** The texture currently tracked for an item, or null. */
	public static RetroTexture getTrackedTexture(Item item) {
		for (ItemEntry entry : trackedItems) {
			if (entry.item() == item) {
				return entry.texture();
			}
		}
		return null;
	}

	/**
	 * Track an item for texture update during StationAPI resolution.
	 * After resolution, the item's texture is set via StationAPI's setTexture.
	 */
	public static void trackItem(Item item, RetroTexture texture) {
		trackedItems.add(new ItemEntry(item, texture));
	}

	// --- which atlas a block's flat icon comes from ---------------------------------------------

	// Keyed by the Item, not its id: ids move when a world's id map or a server's table remaps them,
	// and a numeric key would then flag whatever item moved onto the old id (wrong atlas, wrong icon).
	private static final Set<Item> itemAtlasSprites = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

	private static boolean ownSprite(int itemId) {
		Item item = itemId >= 0 && itemId < Item.ITEMS.length ? Item.ITEMS[itemId] : null;
		return item != null && itemAtlasSprites.contains(item);
	}

	/**
	 * Gives a BLOCK's item a flat icon drawn from the item atlas, and registers it there.
	 *
	 * <p>Only blocks need this. A modded block's icon reads from the terrain atlas by default (what a
	 * modded torch or ladder wants). A door, a sign or anything whose icon is a drawing of the thing
	 * wants an ordinary item texture in {@code textures/item/} instead; it must be declared here, or
	 * the sprite index points into one atlas while the other is bound.
	 *
	 * @param item    the block's item, from {@code Item.ITEMS[block.id]}
	 * @param texture an item texture, from {@link #getOrAddItemTexture}
	 */
	public static void setItemSprite(Item item, RetroTexture texture) {
		if (item == null || texture == null) {
			return;
		}
		item.setTextureId(texture.id);
		itemAtlasSprites.add(item);
		trackItem(item, texture);
	}

	/**
	 * Whether an item's flat icon is drawn from the terrain atlas rather than the item atlas. True for a
	 * modded block by default, and false once it has declared an icon with {@link #setItemSprite}.
	 *
	 * <p>Read by the renderers on every icon drawn, so it is a set lookup and not a scan.
	 */
	public static boolean drawsFromTerrainAtlas(int itemId) {
		return RetroAPI.isBlock(itemId) && !ownSprite(itemId);
	}

	/**
	 * Whether an item has been given an icon of its own through {@link #setItemSprite}, and so should be
	 * left to report it rather than being pointed back at its block's sprite.
	 */
	public static boolean hasOwnItemSprite(int itemId) {
		return ownSprite(itemId);
	}

	/**
	 * Internal, for the item renderers: the atlas path to bind for an item's flat icon. An item with its own
	 * sprite reads items.png even where a block check (vanilla's, or osl-items') picked terrain.png.
	 * ponytail: assumes own-sprite items are always drawn flat (doors, panes); a side-lit 3D one would need a guard.
	 */
	public static String ownSpriteAtlas(int itemId, String path) {
		return "/terrain.png".equals(path) && ownSprite(itemId) ? "/gui/items.png" : path;
	}

	/**
	 * Called during StationAPI's TextureRegisterEvent.
	 * Registers all textures with StationAPI's atlas and updates RetroTexture.id values.
	 */
	public static void resolveStationAPITextures() {
		// Register terrain textures and update ids
		for (RetroTexture tex : terrainTextures) {
			// At the slot handed out at registration: ids mods copied into ints back then stay right.
			tex.id = StationBridges.get().addTerrainTexture(tex.getIdentifier().namespace(), tex.getIdentifier().identifier(), tex.registeredId);
		}
		// Update tracked block sprites
		for (BlockEntry entry : trackedBlocks) {
			entry.block.textureId = entry.texture.id;
		}

		// Register item textures and update ids
		for (RetroTexture tex : itemTextures) {
			tex.id = StationBridges.get().addItemTexture(tex.getIdentifier().namespace(), tex.getIdentifier().identifier(), tex.registeredId);
		}
		// Use setTexture for tracked items (handles StationAPI renderer internals)
		for (ItemEntry entry : trackedItems) {
			StationBridges.get().setItemTexture(entry.item, entry.texture.getIdentifier().namespace(), entry.texture.getIdentifier().identifier());
		}
	}

	/** Terrain textures for AtlasExpander (without StationAPI). */
	public static List<RetroTexture> getTerrainTextures() {
		return Collections.unmodifiableList(terrainTextures);
	}

	/** Item textures for AtlasExpander (without StationAPI). */
	public static List<RetroTexture> getItemTextures() {
		return Collections.unmodifiableList(itemTextures);
	}

	private record BlockEntry(Block block, RetroTexture texture) {}
	private record ItemEntry(Item item, RetroTexture texture) {}
}
