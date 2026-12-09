package com.periut.retroapi.compat;

import com.periut.retroapi.dimension.TeleportationManager;
import net.minecraft.achievement.Achievement;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.List;
import java.util.function.IntFunction;

/**
 * Seam between RetroAPI core and the optional StationAPI compatibility module. Core code calls these methods
 * (always behind a {@code FabricLoader.isModLoaded("stationapi")} gate) through {@link StationBridges#get()};
 * the real implementation lives in the separate {@code retroapi-stationapi} mod and is loaded reflectively, so
 * core itself carries <b>no compile-time or runtime dependency on StationAPI</b>.
 *
 * <p>Every method takes only vanilla / primitive types - no StationAPI type ever crosses this boundary - which
 * is what lets the interface live in core without pulling StationAPI onto the classpath.
 */
public interface StationBridge {

	/**
	 * @param itemFactory the block's own item form, built from the item id. A block that asked for a
	 *                    subclass of {@link BlockItem} needs that subclass here too:
	 *                    placement rules, custom use behaviour and inventory rendering all live on it, and
	 *                    substituting a plain BlockItem silently drops every one of them.
	 */
	void registerBlock(String namespace, String path, Block block,
		IntFunction<BlockItem> itemFactory);

	void registerItem(String namespace, String path, Item item);

	void registerLangPath();

	void bindAchievement(Achievement achievement, String namespace, String path);

	/** @return sprite index allocated by StationAPI's terrain atlas. */
	int addTerrainTexture(String namespace, String path);

	/** @return sprite index allocated by StationAPI's GUI-items atlas. */
	int addItemTexture(String namespace, String path);

	/**
	 * {@link #addTerrainTexture(String, String)}, placing the sprite at {@code wantedIndex} when that index
	 * of StationAPI's terrain atlas is free, so a sprite index a mod captured before resolution stays valid.
	 */
	default int addTerrainTexture(String namespace, String path, int wantedIndex) {
		return addTerrainTexture(namespace, path);
	}

	/** {@link #addTerrainTexture(String, String, int)} for the GUI-items atlas. */
	default int addItemTexture(String namespace, String path, int wantedIndex) {
		return addItemTexture(namespace, path);
	}

	void setItemTexture(Item item, String namespace, String path);

	void addShapedRecipe(ItemStack output, Object... recipe);

	void addShapelessRecipe(ItemStack output, Object... ingredients);

	void addSmeltingRecipe(int inputId, ItemStack output);

	/** Stack (id + metadata) smelting through StationAPI's {@code SmeltingRegistry}. */
	default void addMetaSmeltingRecipe(ItemStack input, ItemStack output) {}

	/** StationAPI's stack-aware smelting result, or null. */
	default ItemStack smeltingResult(ItemStack input) { return null; }

	/**
	 * Mirror a RetroAPI teleport manager onto the player's StationAPI {@code TeleportationManager} slot so a
	 * RetroAPI portal teleports through StationAPI's dimension system.
	 */
	void attachPortal(PlayerEntity player, TeleportationManager retroManager);

	/**
	 * Dimension identifiers ({@code "namespace:path"}) StationAPI's own registry knows about, or an empty
	 * list when its dimension module is absent. RetroAPI's command layer merges these with its own registry
	 * so a StationAPI dimension is suggested and reachable exactly like a RetroAPI one.
	 */
	List<String> dimensionIds();

	/**
	 * Move a player into a StationAPI-registered dimension.
	 *
	 * @return false when nothing is registered under that identifier
	 */
	boolean switchDimension(PlayerEntity player, String identifier);

	/** The StationAPI identifier for a dimension serial id, or null when it does not own that id. */
	String dimensionIdentifier(int serialId);

	/** Every item identifier ({@code "namespace:path"}) in StationAPI's item registry. */
	List<String> itemIdentifiers();

	/** Numeric item id StationAPI resolves an identifier to, or {@code -1}. */
	int itemId(String identifier);

	/**
	 * Numeric block id StationAPI resolves an identifier to, or {@code -1}.
	 *
	 * <p>Under StationAPI a mod registers its blocks THERE, not in RetroAPI's registry, so anything
	 * resolving a namespaced block name (e.g. {@code #mineable/*} tool tags) has to ask both.
	 */
	int blockId(String identifier);

	/** The identifier StationAPI registered an item under, or null. */
	String itemIdentifier(Item item);

	/**
	 * The key code of the sprint keybind StationAPI registered for RetroAPI, or {@code -1} before it
	 * exists. StationAPI has a controls screen, so under it the sprint key is a real rebindable
	 * binding rather than RetroAPI's fixed default.
	 */
	int sprintKeyCode();

	/**
	 * What creative pick-block gives for the block at a position, as StationAPI sees it: a BHCreative
	 * {@code BlockSelectAPI} converter, else a StationAPI mod block's own item ({@code asItem}). Null when
	 * RetroAPI's own pick table ({@code ObtainableItems.pickedItemId}) should answer, as it does for vanilla
	 * and RetroAPI blocks. A default method, so a bridge built before it still links.
	 */
	default ItemStack pickBlockStack(net.minecraft.world.World world, int x, int y, int z) {
		return null;
	}

	/**
	 * What creative pick-block gives for the multipart part under the crosshair (NyaLib multipart: a
	 * microblock's cover/panel/slab item), or null when the crosshair is on no such part.
	 */
	default ItemStack pickMultipartStack() {
		return null;
	}

	/**
	 * Client: the sprite {@code id} (e.g. {@code "minecraft:block/cobblestone"}) in StationAPI's game atlas,
	 * as an opaque handle, or null before the atlas exists. A rebuilt atlas (texture pack switch, resource
	 * reload) hands out a new handle, so comparing handles detects a rebuild.
	 */
	default Object atlasSprite(String id) {
		return null;
	}

	/** Client: the handle's base frame as row-major ARGB ({@code width * height} ints, square sprites only), or null. */
	default int[] atlasSpritePixels(Object sprite) {
		return null;
	}

	/** Client: overwrite the handle's base frame with ARGB pixels of the same size and upload it to the atlas. */
	default boolean uploadAtlasSprite(Object sprite, int[] argb) {
		return false;
	}
}
