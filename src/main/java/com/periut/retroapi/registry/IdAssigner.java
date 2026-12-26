package com.periut.retroapi.registry;

import com.periut.retroapi.registry.event.IdAssignCallback;
import java.util.Collections;
import java.util.function.IntPredicate;
import com.periut.retroapi.dimension.DimensionRegistration;
import com.periut.retroapi.dimension.RetroDimensionRegistry;
import com.periut.retroapi.mixin.register.FireBlockAccessor;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.ornithemc.osl.networking.api.PacketBuffer;

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.List;

public class IdAssigner {
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI/IdAssigner");

	public static void assignIds(File worldDir) {
		File idMapFile = new File(worldDir, "retroapi/id_map.dat");
		IdMap idMap = new IdMap();
		idMap.load(idMapFile);

		StandInItem.clear();
		IdAssignCallback.EVENT.invoker().beforeAssign(worldDir, idMap);

		// Purge stale entries for blocks/items no longer registered
		idMap.purgeStaleEntries(RetroRegistry.getBlocks(), RetroRegistry.getItems());
		yieldTakenIds(idMap);

		// Every id this pass moves is collected, then applied to everything still holding the OLD number
		// (recipes, smelting, fuels, achievement icons, mod-cached stacks). Collect first, apply once:
		// two content entries can swap slots, and a per-move fixup would then undo itself.
		IdRemap remap = new IdRemap();
		assignBlockIds(idMap, remap);
		assignItemIds(idMap, remap);
		assignDimensionIds(idMap);

		idMap.save(idMapFile);

		remap.apply();
	}

	/**
	 * Takes numbers out of the map that content RetroAPI does not own holds by now (a mod with fixed ids, added after
	 * the world was made): moving RetroAPI's content onto them would destroy it. RetroAPI's content is saved by name,
	 * so it can have another number.
	 */
	static void yieldTakenIds(IdMap idMap) {
		Set<Object> owned = Collections.newSetFromMap(new IdentityHashMap<>());
		for (BlockRegistration reg : RetroRegistry.getBlocks()) {
			owned.add(reg.getBlock());
			owned.add(reg.getBlockItem());
		}
		for (ItemRegistration reg : RetroRegistry.getItems()) {
			owned.add(reg.getItem());
		}
		// A block's item is whatever its mod put there, so the block decides where there is one.
		IntPredicate taken = id -> {
			Block block = id >= 0 && id < Block.BLOCKS.length ? Block.BLOCKS[id] : null;
			if (block != null) return !owned.contains(block);
			Item item = id >= 0 && id < Item.ITEMS.length ? Item.ITEMS[id] : null;
			return item != null && !owned.contains(item);
		};
		idMap.getBlockIds().values().removeIf(taken::test);
		idMap.getItemIds().values().removeIf(taken::test);
	}

	public static void saveCurrentIds(File worldDir) {
		File idMapFile = new File(worldDir, "retroapi/id_map.dat");
		// Load first so the existing (stable) dimension serial ids are preserved across reopen - the
		// DIM<n>/ folders and player-NBT ids depend on them. Block/item ids are then refreshed from the
		// current (StationAPI-managed) registry state.
		IdMap idMap = new IdMap();
		idMap.load(idMapFile);

		for (BlockRegistration reg : RetroRegistry.getBlocks()) {
			idMap.putBlockId(reg.getId(), reg.getBlock().id);
		}
		for (ItemRegistration reg : RetroRegistry.getItems()) {
			idMap.putItemId(reg.getId(), reg.getItem().id);
		}
		assignDimensionIds(idMap);

		idMap.save(idMapFile);
		LOGGER.debug("Saved current ID map for {} blocks, {} items and {} dimensions",
			RetroRegistry.getBlocks().size(), RetroRegistry.getItems().size(), RetroDimensionRegistry.getAll().size());
	}

	/**
	 * Assign each registered modded dimension a STABLE serial id (persisted in the id_map "dimensions"
	 * section, reused across reopen) and write it back onto the {@link DimensionRegistration}. Serial
	 * ids start at 2 (vanilla -1/0/1 reserved). Stale (mod-removed) entries are purged. This runs in
	 * both the StationAPI and non-StationAPI save paths so the dimension identifier->id map always
	 * exists on disk for datafixer world conversions.
	 */
	private static void assignDimensionIds(IdMap idMap) {
		List<DimensionRegistration> dimensions = RetroDimensionRegistry.getAll();
		if (dimensions.isEmpty()) return;

		Set<NamespacedIdentifier> active = new HashSet<>();
		for (DimensionRegistration reg : dimensions) {
			active.add(reg.getId());
		}
		idMap.getDimensionIds().keySet().removeIf(id -> !active.contains(id));

		Set<Integer> used = new HashSet<>(idMap.getDimensionIds().values());
		for (DimensionRegistration reg : dimensions) {
			Integer existing = idMap.getDimensionId(reg.getId());
			int serialId;
			if (existing != null) {
				serialId = existing;
			} else {
				serialId = findFreeDimensionId(used);
				used.add(serialId);
				idMap.putDimensionId(reg.getId(), serialId);
			}
			reg.setSerialId(serialId);
		}
	}

	private static int findFreeDimensionId(Set<Integer> used) {
		int id = 2;
		while (used.contains(id)) id++;
		return id;
	}

	private static void assignBlockIds(IdMap idMap, IdRemap remap) {
		Block[] byId = Block.BLOCKS;
		Set<Integer> usedIds = new HashSet<>();

		// Collect all currently used vanilla block IDs
		for (int i = 0; i < byId.length; i++) {
			if (byId[i] != null) {
				boolean isRetroBlock = false;
				for (BlockRegistration reg : RetroRegistry.getBlocks()) {
					if (reg.getBlock() == byId[i]) {
						isRetroBlock = true;
						break;
					}
				}
				if (!isRetroBlock) {
					usedIds.add(i);
				}
			}
		}

		// Also mark IDs already assigned in the map as used
		for (int id : idMap.getBlockIds().values()) {
			usedIds.add(id);
		}

		Map<Block, SlotProps> props = snapshotSlotProps();

		for (BlockRegistration reg : RetroRegistry.getBlocks()) {
			Block block = reg.getBlock();
			int currentId = block.id;
			Integer mappedId = idMap.getBlockId(reg.getId());

			int targetId;
			if (mappedId != null) {
				targetId = mappedId;
			} else {
				// Assign new ID
				targetId = findFreeBlockId(usedIds);
				idMap.putBlockId(reg.getId(), targetId);
				usedIds.add(targetId);
			}

			if (currentId != targetId) {
				remapBlock(reg, currentId, targetId, props.get(block));
				remap.record(currentId, targetId);
			}
		}
	}

	private static void assignItemIds(IdMap idMap, IdRemap remap) {
		Item[] byId = Item.ITEMS;
		Set<Integer> usedIds = new HashSet<>();

		// Collect all currently used vanilla item IDs (raw, including the +256 offset)
		for (int i = 256; i < byId.length; i++) {
			if (byId[i] != null) {
				boolean isRetroItem = false;
				for (ItemRegistration reg : RetroRegistry.getItems()) {
					if (reg.getItem() == byId[i]) {
						isRetroItem = true;
						break;
					}
				}
				if (!isRetroItem) {
					usedIds.add(i);
				}
			}
		}

		for (int id : idMap.getItemIds().values()) {
			usedIds.add(id);
		}

		for (ItemRegistration reg : RetroRegistry.getItems()) {
			Item item = reg.getItem();
			int currentId = item.id;
			Integer mappedId = idMap.getItemId(reg.getId());

			int targetId;
			if (mappedId != null) {
				targetId = mappedId;
			} else {
				targetId = findFreeItemId(usedIds);
				idMap.putItemId(reg.getId(), targetId);
				usedIds.add(targetId);
			}

			if (currentId != targetId) {
				remapItem(item, currentId, targetId);
				remap.record(currentId, targetId);
			}

			LOGGER.debug("Assigned item {} -> ID {}", reg.getId(), targetId);
		}
	}

	private static int findFreeBlockId(Set<Integer> usedIds) {
		Item[] itemById = Item.ITEMS;
		// Start at 256 to keep all RetroAPI blocks in extended storage range
		for (int i = 256; i < Block.BLOCKS.length; i++) {
			if (!usedIds.contains(i) && (i >= itemById.length || itemById[i] == null || itemById[i] instanceof BlockItem)) {
				return i;
			}
		}
		throw new RuntimeException("No free block IDs available");
	}

	private static int findFreeItemId(Set<Integer> usedIds) {
		// Item IDs stored with +256 offset
		for (int i = 2256; i < 32000; i++) {
			if (!usedIds.contains(i)) {
				return i;
			}
		}
		for (int i = 256; i < 2256; i++) {
			if (!usedIds.contains(i)) {
				return i;
			}
		}
		throw new RuntimeException("No free item IDs available");
	}

	public static void growBlockArraysIfNeeded(int minSize) {
		if (minSize < Block.BLOCKS.length) return;
		int newSize = Block.BLOCKS.length;
		while (newSize <= minSize) newSize *= 2;
		Block.BLOCKS = Arrays.copyOf(Block.BLOCKS, newSize);
		Block.BLOCKS_OPAQUE = Arrays.copyOf(Block.BLOCKS_OPAQUE, newSize);
		Block.BLOCKS_LIGHT_OPACITY = Arrays.copyOf(Block.BLOCKS_LIGHT_OPACITY, newSize);
		Block.BLOCKS_ALLOW_VISION = Arrays.copyOf(Block.BLOCKS_ALLOW_VISION, newSize);
		Block.BLOCKS_WITH_ENTITY = Arrays.copyOf(Block.BLOCKS_WITH_ENTITY, newSize);
		Block.BLOCKS_RANDOM_TICK = Arrays.copyOf(Block.BLOCKS_RANDOM_TICK, newSize);
		Block.BLOCKS_LIGHT_LUMINANCE = Arrays.copyOf(Block.BLOCKS_LIGHT_LUMINANCE, newSize);
		Block.BLOCKS_IGNORE_META_UPDATE = Arrays.copyOf(Block.BLOCKS_IGNORE_META_UPDATE, newSize);
		LOGGER.debug("Grew block arrays to size {}", newSize);
	}

	/**
	 * The per-id table values of one block (Block.BLOCKS_* arrays and fire chances), read BEFORE a remap
	 * pass moves anything. Reading them from the old slot during the pass is wrong as soon as two blocks
	 * trade or chain slots (A -> B's slot, then B -> C): B's old slot then already holds A's values, so B
	 * would inherit A's luminance / block-entity / random-tick flags. That is how a lit lamp (light 15)
	 * ended up with light 0 after a world's saved id map moved it.
	 */
	private record SlotProps(int luminance, int opacity, boolean withEntity, boolean randomTick,
							 boolean ignoreMetaUpdate, int burnChance, int spreadChance) {}

	private static Map<Block, SlotProps> snapshotSlotProps() {
		Map<Block, SlotProps> out = new IdentityHashMap<>();
		int[] burn = ((FireBlockAccessor) Block.FIRE).retroapi$getBurnChances();
		int[] spread = ((FireBlockAccessor) Block.FIRE).retroapi$getSpreadChances();
		for (BlockRegistration reg : RetroRegistry.getBlocks()) {
			Block block = reg.getBlock();
			int id = block.id;
			if (id < 0 || id >= Block.BLOCKS.length || Block.BLOCKS[id] != block) continue;
			out.put(block, new SlotProps(Block.BLOCKS_LIGHT_LUMINANCE[id], Block.BLOCKS_LIGHT_OPACITY[id],
				Block.BLOCKS_WITH_ENTITY[id], Block.BLOCKS_RANDOM_TICK[id], Block.BLOCKS_IGNORE_META_UPDATE[id],
				id < burn.length ? burn[id] : 0, id < spread.length ? spread[id] : 0));
		}
		return out;
	}

	private static void remapBlock(BlockRegistration reg, int oldId, int newId, SlotProps snap) {
		Block block = reg.getBlock();
		growBlockArraysIfNeeded(newId);
		Block[] byId = Block.BLOCKS;

		// Save values before clearing. Prefer the pre-pass snapshot: the old slot may already have been
		// overwritten by another block moved into it earlier in this pass.
		boolean ownsOld = oldId >= 0 && oldId < byId.length && byId[oldId] == block;
		int[] burnChances = ((FireBlockAccessor) Block.FIRE).retroapi$getBurnChances();
		int[] spreadChances = ((FireBlockAccessor) Block.FIRE).retroapi$getSpreadChances();
		if (snap == null && ownsOld) {
			snap = new SlotProps(Block.BLOCKS_LIGHT_LUMINANCE[oldId], Block.BLOCKS_LIGHT_OPACITY[oldId],
				Block.BLOCKS_WITH_ENTITY[oldId], Block.BLOCKS_RANDOM_TICK[oldId], Block.BLOCKS_IGNORE_META_UPDATE[oldId],
				oldId < burnChances.length ? burnChances[oldId] : 0, oldId < spreadChances.length ? spreadChances[oldId] : 0);
		}
		int lightValue = snap != null ? snap.luminance() : 0;
		boolean hasBlockEntity = snap != null && snap.withEntity();
		boolean ticksRandomly = snap != null && snap.randomTick();
		int burnChance = snap != null ? snap.burnChance() : 0;
		int spreadChance = snap != null ? snap.spreadChance() : 0;
		// An explicit opacity (leaves-style 1..254, set via setOpacity/.opacity()) moves with the block;
		// otherwise keep the existing opaque ? 255 : 0 recomputation.
		int opacity = block.isOpaque() ? 255 : 0;
		if (snap != null && snap.opacity() > 0 && snap.opacity() < 255) opacity = snap.opacity();

		// Clear old slot only if it's actually this block
		if (ownsOld) {
			byId[oldId] = null;
			Block.BLOCKS_OPAQUE[oldId] = false;
			Block.BLOCKS_LIGHT_OPACITY[oldId] = 0;
			Block.BLOCKS_ALLOW_VISION[oldId] = false;
			Block.BLOCKS_WITH_ENTITY[oldId] = false;
			Block.BLOCKS_RANDOM_TICK[oldId] = false;
			Block.BLOCKS_LIGHT_LUMINANCE[oldId] = 0;
			Block.BLOCKS_IGNORE_META_UPDATE[oldId] = false;
			if (oldId < burnChances.length) burnChances[oldId] = 0;
			if (oldId < spreadChances.length) spreadChances[oldId] = 0;
		}

		// Set new slot
		byId[newId] = block;
		Block.BLOCKS_OPAQUE[newId] = block.isOpaque();
		Block.BLOCKS_LIGHT_OPACITY[newId] = opacity;
		Block.BLOCKS_ALLOW_VISION[newId] = !block.material.blocksVision();
		Block.BLOCKS_WITH_ENTITY[newId] = hasBlockEntity;
		Block.BLOCKS_RANDOM_TICK[newId] = ticksRandomly;
		com.periut.retroapi.storage.ChunkExtendedBlocks.randomTickEpoch++;
		Block.BLOCKS_LIGHT_LUMINANCE[newId] = lightValue;
		Block.BLOCKS_IGNORE_META_UPDATE[newId] = snap != null && snap.ignoreMetaUpdate();
		// Fire flammability registered via RetroFlammability follows the block to its new id
		if (newId < burnChances.length) burnChances[newId] = burnChance;
		if (newId < spreadChances.length) spreadChances[newId] = spreadChance;

		// Update the block's id field
		block.id = newId;

		// Remap the corresponding BlockItem using the registration's stored reference
		BlockItem blockItem = reg.getBlockItem();
		if (blockItem != null) {
			// Clear old Item.BY_ID slot only if it still points to this block's item
			Item[] itemById = Item.ITEMS;
			if (oldId >= 0 && oldId < itemById.length && itemById[oldId] == blockItem) {
				itemById[oldId] = null;
			}
			itemById[newId] = blockItem;
			blockItem.id = newId;
			blockItem.blockId = newId;
		}

		LOGGER.debug("Remapped block {} from {} to {}", reg.getId(), oldId, newId);
	}

	private static void remapItem(Item item, int oldId, int newId) {
		Item[] byId = Item.ITEMS;

		// Clear old slot
		if (oldId >= 0 && oldId < byId.length && byId[oldId] == item) {
			byId[oldId] = null;
		}

		// Set new slot
		byId[newId] = item;

		// Update the item's id field
		item.id = newId;

		LOGGER.debug("Remapped item from {} to {}", oldId, newId);
	}

	/**
	 * Content the server doesn't have is not in its table, and the server's content may just have taken its
	 * slot. Without a slot of its own it would be missing from the next singleplayer world too: the pass
	 * there sees only that its id is already right. Give it a free one. {@code props} and {@code placedItems}
	 * hold what had a slot before the table was applied.
	 */
	private static void moveDisplaced(Set<Integer> serverIds, Map<Block, SlotProps> props, Set<Item> placedItems,
			IdRemap remap) {
		// Blocks and items share one id space, through the block items.
		Set<Integer> usedIds = new HashSet<>(serverIds);
		for (int i = 0; i < Block.BLOCKS.length; i++) {
			if (Block.BLOCKS[i] != null) usedIds.add(i);
		}
		for (int i = 0; i < Item.ITEMS.length; i++) {
			if (Item.ITEMS[i] != null) usedIds.add(i);
		}

		for (BlockRegistration reg : RetroRegistry.getBlocks()) {
			Block block = reg.getBlock();
			int oldId = block.id;
			if (!props.containsKey(block) || Block.BLOCKS[oldId] == block) continue;
			int newId = findFreeBlockId(usedIds);
			usedIds.add(newId);
			remapBlock(reg, oldId, newId, props.get(block));
			remap.record(oldId, newId);
		}
		for (Item item : placedItems) {
			int oldId = item.id;
			if (Item.ITEMS[oldId] == item) continue;
			int newId = findFreeItemId(usedIds);
			usedIds.add(newId);
			remapItem(item, oldId, newId);
			remap.record(oldId, newId);
		}
	}

	/**
	 * Applies the server's id table. Returns every block id whose block changed (each moved block's old and
	 * new id): anything the client already made from one of those ids, such as a block entity of a chunk
	 * that arrived first, was made from the wrong block.
	 */
	public static Set<Integer> applyFromNetwork(PacketBuffer buffer) {
		// Same story as assignIds: the server's table can move our content, and every ItemStack built at
		// registration time still holds this client's provisional ids. Collect, then repair in one pass.
		IdRemap remap = new IdRemap();
		Set<Integer> movedBlockIds = new HashSet<>();
		Set<Integer> serverIds = new HashSet<>();
		Map<Block, SlotProps> props = snapshotSlotProps();
		Set<Item> placedItems = new LinkedHashSet<>();
		for (ItemRegistration reg : RetroRegistry.getItems()) {
			if (Item.ITEMS[reg.getItem().id] == reg.getItem()) placedItems.add(reg.getItem());
		}
		int blockCount = buffer.readVarInt();
		for (int i = 0; i < blockCount; i++) {
			String identifier = buffer.readString();
			int numericId = buffer.readVarInt();
			serverIds.add(numericId);

			String[] parts = identifier.split(":", 2);
			if (parts.length != 2) {
				LOGGER.warn("Invalid block identifier from server: {}", identifier);
				continue;
			}
			NamespacedIdentifier retroId = NamespacedIdentifiers.from(parts[0], parts[1]);
			BlockRegistration reg = RetroRegistry.getBlockById(retroId);
			if (reg == null) {
				LOGGER.warn("Server has unknown block: {} (id {}), skipping", identifier, numericId);
				continue;
			}

			Block block = reg.getBlock();
			int currentId = block.id;
			growBlockArraysIfNeeded(numericId);
			if (currentId != numericId) {
				remapBlock(reg, currentId, numericId, props.get(block));
				remap.record(currentId, numericId);
				movedBlockIds.add(currentId);
				movedBlockIds.add(numericId);
				LOGGER.debug("Synced block {} -> ID {} (was {})", identifier, numericId, currentId);
			}
		}

		int itemCount = buffer.readVarInt();
		for (int i = 0; i < itemCount; i++) {
			String identifier = buffer.readString();
			int numericId = buffer.readVarInt();
			serverIds.add(numericId);

			String[] parts = identifier.split(":", 2);
			if (parts.length != 2) {
				LOGGER.warn("Invalid item identifier from server: {}", identifier);
				continue;
			}
			NamespacedIdentifier retroId = NamespacedIdentifiers.from(parts[0], parts[1]);
			ItemRegistration reg = RetroRegistry.getItemById(retroId);
			if (reg == null) {
				LOGGER.warn("Server has unknown item: {} (id {}), skipping", identifier, numericId);
				continue;
			}

			Item item = reg.getItem();
			int currentId = item.id;
			if (currentId != numericId) {
				remapItem(item, currentId, numericId);
				remap.record(currentId, numericId);
				LOGGER.debug("Synced item {} -> ID {} (was {})", identifier, numericId, currentId);
			}
		}

		moveDisplaced(serverIds, props, placedItems, remap);
		remap.apply();
		return movedBlockIds;
	}
}

