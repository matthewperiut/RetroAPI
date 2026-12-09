package com.periut.retroapi.stationapi;

import com.periut.retroapi.compat.StationBridge;
import com.periut.retroapi.dimension.TeleportationManager;
import net.minecraft.achievement.Achievement;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.modificationstation.stationapi.api.client.item.StationRendererItem;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlas;
import net.modificationstation.stationapi.api.client.texture.atlas.Atlases;
import net.modificationstation.stationapi.api.client.texture.atlas.ExpandableAtlas;
import com.periut.retroapi.stationapi.mixin.AtlasAccessor;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.modificationstation.stationapi.api.recipe.CraftingRegistry;
import net.modificationstation.stationapi.api.recipe.SmeltingRegistry;
import net.modificationstation.stationapi.api.registry.BlockRegistry;
import net.modificationstation.stationapi.api.registry.ItemRegistry;
import net.modificationstation.stationapi.api.registry.Registry;
import net.modificationstation.stationapi.api.resource.language.LanguageManager;
import net.modificationstation.stationapi.api.template.achievement.AchievementTemplate;
import net.modificationstation.stationapi.api.util.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * The real {@link StationBridge}, living in the optional {@code retroapi-stationapi} mod. This is the single
 * place that holds StationAPI class references for RetroAPI's imperative registration/recipe/achievement/
 * texture/portal delegation - loaded reflectively by {@code StationBridges} only when StationAPI is present, so
 * RetroAPI core never links against StationAPI.
 */
public final class StationBridgeImpl implements StationBridge {
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI/StationAPI");

	@Override
	public void registerBlock(String namespace, String path, Block block,
			IntFunction<BlockItem> itemFactory) {
		Identifier id = Identifier.of(namespace + ":" + path);
		Registry.register(BlockRegistry.INSTANCE, id, block);

		// Also create and register a BlockItem so ItemStack(Block) works.
		// StationAPI looks up block items via its BLOCK_ITEMS map, which gets
		// populated by BlockItemTracker when a BlockItem is registered in ItemRegistry.
		//
		// Built by the block's own factory, not `new BlockItem(...)`, so a block that registered a
		// BlockItem subclass keeps its placement rules under StationAPI.
		BlockItem blockItem = itemFactory.apply(block.id - 256);
		Registry.register(ItemRegistry.INSTANCE, id, blockItem);

		// Per-registration lines are debug; RetroAPI logs one summary line with the counts.
		LOGGER.debug("Registered block {} with StationAPI", id);
	}

	@Override
	public void registerItem(String namespace, String path, Item item) {
		Identifier id = Identifier.of(namespace + ":" + path);
		Registry.register(ItemRegistry.INSTANCE, id, item);
		LOGGER.debug("Registered item {} with StationAPI", id);
	}

	@Override
	public void registerLangPath() {
		// Null namespace: "@" in assets/<modid>/lang keys becomes <modid> (the file's own namespace), as RetroAPI's
		// LangLoader does. addPath("lang") alone maps "@" to "minecraft", so "tile.@.x0.name" never matched.
		LanguageManager.addPath("lang", null);
		LOGGER.debug("Registered lang path with StationAPI LanguageManager");
	}

	/**
	 * Binds an already-registered RetroAPI achievement into StationAPI's StatRegistry.
	 * StationAPI alpha.6+ requires every achievement to be bound, otherwise the registry
	 * fails to freeze with "Trying to access unbound value".
	 */
	@Override
	public void bindAchievement(Achievement achievement, String namespace, String path) {
		Identifier id = Identifier.of(namespace + ":" + path);
		AchievementTemplate.onConstructor(achievement, id);
		LOGGER.debug("Bound achievement {} into StationAPI StatRegistry", id);
	}

	@Override
	public int addTerrainTexture(String namespace, String path) {
		Identifier texId = Identifier.of(namespace + ":block/" + path);
		Atlas.Sprite sprite = Atlases.getTerrain().addTexture(texId);
		LOGGER.debug("Added terrain texture {} -> sprite {}", texId, sprite.index);
		return sprite.index;
	}

	@Override
	public int addItemTexture(String namespace, String path) {
		Identifier texId = Identifier.of(namespace + ":item/" + path);
		Atlas.Sprite sprite = Atlases.getGuiItems().addTexture(texId);
		LOGGER.debug("Added item texture {} -> sprite {}", texId, sprite.index);
		return sprite.index;
	}

	@Override
	public int addTerrainTexture(String namespace, String path, int wantedIndex) {
		return place(Atlases.getTerrain(), Identifier.of(namespace + ":block/" + path), wantedIndex);
	}

	@Override
	public int addItemTexture(String namespace, String path, int wantedIndex) {
		return place(Atlases.getGuiItems(), Identifier.of(namespace + ":item/" + path), wantedIndex);
	}

	private static boolean unplacedWarned;

	/**
	 * Adds a sprite at {@code wanted}, the slot RetroAPI handed out at registration, when that index is free.
	 *
	 * <p>Mods read a texture's id at registration and keep the int: a block's {@code textureId}
	 * ({@code BlockCustomFlower}), icon arrays, {@code super(id, tex.id)}. StationAPI's atlas numbers sprites
	 * itself, in its own order and without RetroAPI's gaps (the 2x2 blocks flowing liquids reserve), so such an
	 * int named another mod's sprite (RedPower's indigo drew marble brick). Placing the sprite at the same index
	 * makes the early int and the resolved id agree. A texture registered twice under one name gets the one
	 * sprite at both indices. If another mod already holds the index, StationAPI picks one as before.
	 */
	private static int place(ExpandableAtlas atlas, Identifier id, int wanted) {
		AtlasAccessor access = (AtlasAccessor) atlas;
		Int2ObjectMap<Atlas.Sprite> textures = access.retroapi$getTextures();
		int size = access.retroapi$getSize();
		boolean free = wanted >= 0 && !textures.containsKey(wanted);
		Atlas.Sprite existing = atlas.idToTex.get(id);
		if (existing != null) {
			if (existing.index == wanted || !free) {
				return existing.index;
			}
			textures.put(wanted, existing);
			access.retroapi$setSize(Math.max(size, wanted + 1));
			return wanted;
		}
		if (!free) {
			if (!unplacedWarned) {
				unplacedWarned = true;
				LOGGER.warn("Sprite index {} for {} is already taken in StationAPI's {} atlas; RetroAPI textures "
					+ "registered after another mod's may show the wrong sprite where a mod kept an early id",
					wanted, id, atlas.id);
			}
			return atlas.addTexture(id).index;
		}
		access.retroapi$setSize(wanted);
		Atlas.Sprite sprite = atlas.addTexture(id);
		access.retroapi$setSize(Math.max(size, wanted + 1));
		LOGGER.debug("Placed {} at sprite {}", id, sprite.index);
		return sprite.index;
	}

	@Override
	public void setItemTexture(Item item, String namespace, String path) {
		Identifier texId = Identifier.of(namespace + ":item/" + path);
		((StationRendererItem) item).setTexture(texId);
		LOGGER.debug("Set item texture via StationRendererItem: {}", texId);
	}

	@Override
	public void addShapedRecipe(ItemStack output, Object... recipe) {
		CraftingRegistry.addShapedRecipe(output, recipe);
	}

	@Override
	public void addShapelessRecipe(ItemStack output, Object... ingredients) {
		CraftingRegistry.addShapelessRecipe(output, ingredients);
	}

	@Override
	public void addSmeltingRecipe(int inputId, ItemStack output) {
		SmeltingRegistry.addSmeltingRecipe(inputId, output);
	}

	@Override
	public void addMetaSmeltingRecipe(ItemStack input, ItemStack output) {
		SmeltingRegistry.addSmeltingRecipe(input, output);
	}

	@Override
	public ItemStack smeltingResult(ItemStack input) {
		return SmeltingRegistry.getResultFor(input);
	}

	@Override
	public void attachPortal(PlayerEntity player, TeleportationManager retroManager) {
		StationPortalBridge.attach(player, retroManager);
	}

	@Override
	public List<String> dimensionIds() {
		return StationDimensionBridge.ids();
	}

	@Override
	public boolean switchDimension(PlayerEntity player, String identifier) {
		return StationDimensionBridge.switchTo(player, identifier);
	}

	@Override
	public String dimensionIdentifier(int serialId) {
		return StationDimensionBridge.identifierOf(serialId);
	}

	@Override
	public List<String> itemIdentifiers() {
		List<String> ids = new ArrayList<>();
		for (Identifier id : ItemRegistry.INSTANCE.getIds()) {
			ids.add(id.namespace.toString() + ":" + id.path);
		}
		return ids;
	}

	@Override
	public int itemId(String identifier) {
		Identifier id = Identifier.tryParse(identifier);
		return id == null ? -1 : ItemRegistry.INSTANCE.getOrEmpty(id).map(item -> item.id).orElse(-1);
	}

	@Override
	public int blockId(String identifier) {
		Identifier id = Identifier.tryParse(identifier);
		return id == null ? -1 : BlockRegistry.INSTANCE.getOrEmpty(id).map(block -> block.id).orElse(-1);
	}

	@Override
	public int sprintKeyCode() {
		return SprintKeybindListener.keyCode();
	}

	@Override
	public ItemStack pickBlockStack(net.minecraft.world.World world, int x, int y, int z) {
		net.modificationstation.stationapi.api.block.BlockState state =
			((net.modificationstation.stationapi.api.world.BlockStateView) world).getBlockState(x, y, z);
		if (state == null || state.isAir()) {
			return null;
		}
		Block block = state.getBlock();
		int meta = world.getBlockMeta(x, y, z);
		if (paulevs.bhcreative.api.BlockSelectAPI.hasConverter(block)) {
			return paulevs.bhcreative.api.BlockSelectAPI.convert(state, meta);
		}
		Item item = ((net.modificationstation.stationapi.api.item.ItemConvertible) block).asItem();
		if (item == null) {
			return null;
		}
		// RetroAPI's table already answers when the block's numeric id names its own item (vanilla, RetroAPI
		// blocks; it also swaps lit furnaces, door blocks...). StationAPI mod blocks' items live at other ids,
		// so the table finds nothing (or something unrelated) for them: those take StationAPI's asItem.
		int tableId = com.periut.retroapi.register.item.ObtainableItems.pickedItemId(block.id);
		if (tableId > 0 && tableId < Item.ITEMS.length && Item.ITEMS[tableId] != null
				&& (tableId != block.id || Item.ITEMS[tableId] == item)) {
			return null;
		}
		return new ItemStack(item, 1, item.hasSubtypes() ? meta : 0);
	}

	@Override
	public ItemStack pickMultipartStack() {
		if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("nyalib")) {
			return null;
		}
		try {
			// NyaLib is not on this module's classpath: its own (unmapped, mod-defined) names, reflectively.
			Object minecraft = net.fabricmc.loader.api.FabricLoader.getInstance().getGameInstance();
			Object hit = minecraft.getClass().getMethod("getMultipartCrosshairTarget").invoke(minecraft);
			if (hit == null) {
				return null;
			}
			Object component = hit.getClass().getField("component").get(hit);
			if (component == null) {
				return null;
			}
			Class<?> type = component.getClass();
			// The part's own item: a pick override if the mod has one, else its drop, else (microblocks) the
			// stack of its own shape and material.
			for (java.lang.reflect.Method m : type.getMethods()) {
				if (m.getParameterCount() == 0 && ItemStack.class.isAssignableFrom(m.getReturnType())
						&& (m.getName().equals("getPickStack") || m.getName().equals("getPickedStack"))) {
					ItemStack stack = (ItemStack) m.invoke(component);
					if (stack != null) {
						return single(stack);
					}
				}
			}
			Object drops = type.getMethod("getDropList").invoke(component);
			if (drops instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof ItemStack stack) {
				return single(stack);
			}
			java.lang.reflect.Method closest = type.getMethod("getClosestItemType");
			Object itemType = closest.invoke(component);
			if (itemType != null) {
				Object stack = type.getMethod("createStack", closest.getReturnType()).invoke(component, itemType);
				if (stack instanceof ItemStack itemStack) {
					return single(itemStack);
				}
			}
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			// Not a multipart part this knows how to pick: fall back to the block under it.
		}
		return null;
	}

	private static ItemStack single(ItemStack stack) {
		ItemStack copy = stack.copy();
		copy.count = 1;
		return copy;
	}

	@Override
	public String itemIdentifier(Item item) {
		Identifier id = ItemRegistry.INSTANCE.getId(item);
		return id == null ? null : id.namespace.toString() + ":" + id.path;
	}

	// Client-only StationAPI renderer types live in StationAtlasSprites so this common class never links them.
	@Override
	public Object atlasSprite(String id) {
		return StationAtlasSprites.sprite(id);
	}

	@Override
	public int[] atlasSpritePixels(Object sprite) {
		return StationAtlasSprites.pixels(sprite);
	}

	@Override
	public boolean uploadAtlasSprite(Object sprite, int[] argb) {
		return StationAtlasSprites.upload(sprite, argb);
	}
}
