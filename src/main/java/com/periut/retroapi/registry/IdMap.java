package com.periut.retroapi.registry;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;
import com.periut.retroapi.storage.SidecarIo;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class IdMap {
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI/IdMap");

	private final Map<NamespacedIdentifier, Integer> blockIds = new HashMap<>();
	private final Map<NamespacedIdentifier, Integer> itemIds = new HashMap<>();
	private final Map<NamespacedIdentifier, Integer> dimensionIds = new HashMap<>();

	public void load(File file) {
		if (!file.exists()) {
			return;
		}
		try (FileInputStream fis = new FileInputStream(file)) {
			NbtCompound root = NbtIo.readCompressed(fis);
			loadSection(root, "blocks", blockIds);
			loadSection(root, "items", itemIds);
			loadSection(root, "dimensions", dimensionIds);

			LOGGER.debug("Loaded ID map with {} blocks and {} items", blockIds.size(), itemIds.size());
		} catch (IOException e) {
			LOGGER.error("Failed to load ID map", e);
		}
	}

	private static void loadSection(NbtCompound root, String name, Map<NamespacedIdentifier, Integer> into) {
		if (!root.contains(name)) {
			return;
		}
		NbtCompound section = root.getCompound(name);
		for (NbtElement element : section.values()) {
			String key = element.getKey();
			String[] parts = key.split(":", 2);
			if (parts.length == 2) {
				into.put(NamespacedIdentifiers.from(parts[0], parts[1]), section.getInt(key));
			}
		}
	}

	private static NbtCompound toSection(Map<NamespacedIdentifier, Integer> ids) {
		NbtCompound section = new NbtCompound();
		for (Map.Entry<NamespacedIdentifier, Integer> entry : ids.entrySet()) {
			section.putInt(entry.getKey().toString(), entry.getValue());
		}
		return section;
	}

	public void save(File file) {
		NbtCompound root = new NbtCompound();
		root.put("blocks", toSection(blockIds));
		root.put("items", toSection(itemIds));
		root.put("dimensions", toSection(dimensionIds));

		// Synchronous but ATOMIC (tmp+rename): a torn id_map.dat would scramble every modded id
		// in the world on the next load, so this file must never be truncate-overwritten in place.
		try {
			SidecarIo.writeNow(file, SidecarIo.snapshot(root));
			LOGGER.debug("Saved ID map with {} blocks and {} items", blockIds.size(), itemIds.size());
		} catch (IOException e) {
			LOGGER.error("Failed to save ID map", e);
		}
	}

	public Integer getBlockId(NamespacedIdentifier id) {
		return blockIds.get(id);
	}

	public Integer getItemId(NamespacedIdentifier id) {
		return itemIds.get(id);
	}

	public void putBlockId(NamespacedIdentifier id, int numericId) {
		blockIds.put(id, numericId);
	}

	public void putItemId(NamespacedIdentifier id, int numericId) {
		itemIds.put(id, numericId);
	}

	public Integer getDimensionId(NamespacedIdentifier id) {
		return dimensionIds.get(id);
	}

	public void putDimensionId(NamespacedIdentifier id, int serialId) {
		dimensionIds.put(id, serialId);
	}

	public Map<NamespacedIdentifier, Integer> getDimensionIds() {
		return dimensionIds;
	}

	public Map<NamespacedIdentifier, Integer> getBlockIds() {
		return blockIds;
	}

	public Map<NamespacedIdentifier, Integer> getItemIds() {
		return itemIds;
	}

	public void purgeStaleEntries(List<BlockRegistration> blocks, List<ItemRegistration> items) {
		Set<NamespacedIdentifier> activeBlocks = new HashSet<>();
		for (BlockRegistration reg : blocks) {
			activeBlocks.add(reg.getId());
		}
		Set<NamespacedIdentifier> activeItems = new HashSet<>();
		for (ItemRegistration reg : items) {
			activeItems.add(reg.getId());
		}

		int removedBlocks = blockIds.size();
		blockIds.keySet().retainAll(activeBlocks);
		removedBlocks -= blockIds.size();
		int removedItems = itemIds.size();
		itemIds.keySet().retainAll(activeItems);
		removedItems -= itemIds.size();

		if (removedBlocks > 0 || removedItems > 0) {
			LOGGER.debug("Purged {} stale block and {} stale item entries from ID map", removedBlocks, removedItems);
		}
	}
}
