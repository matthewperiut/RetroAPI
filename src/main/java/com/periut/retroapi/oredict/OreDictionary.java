package com.periut.retroapi.oredict;

import com.periut.retroapi.registry.IdRemap;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Name to item-stack registry for cross-mod recipes ({@code "ingotCopper"}, {@code "oreTin"}), the same model as
 * Forge's {@code OreDictionary}. Matching is by item id and exact metadata.
 *
 * <p>Not built on {@link com.periut.retroapi.tag.RetroTags}: tags hold whole Blocks/Items and cannot tell
 * metadata apart, while ore entries often differ only by meta (one ore block, many ores).
 *
 * <p>Registration order between mods is unspecified, so mods that react to ores (Forge's {@code IOreHandler})
 * use {@link #addListener}: it replays every existing entry, then hears each new one.
 */
public final class OreDictionary {
	/** Called once per (name, stack) entry. */
	@FunctionalInterface
	public interface Listener {
		void onOreRegistered(String name, ItemStack stack);
	}

	private static final Map<String, List<ItemStack>> ORES = new LinkedHashMap<>();
	private static final List<Listener> LISTENERS = new ArrayList<>();

	private OreDictionary() {
	}

	/** Adds a copy of the stack (count ignored) under the name and notifies listeners. */
	public static void register(String name, ItemStack stack) {
		ItemStack entry = new ItemStack(stack.itemId, 1, stack.getDamage());
		ORES.computeIfAbsent(name, k -> new ArrayList<>()).add(entry);
		for (Listener listener : List.copyOf(LISTENERS)) {
			listener.onOreRegistered(name, entry.copy());
		}
	}

	/** Registers an item or block id (they share one id space) with metadata 0. */
	public static void register(String name, int id) {
		register(name, new ItemStack(id, 1, 0));
	}

	/** Registers an item or block id with the given metadata. */
	public static void register(String name, int id, int meta) {
		register(name, new ItemStack(id, 1, meta));
	}

	public static void register(String name, Block block) {
		register(name, block.id);
	}

	public static void register(String name, Item item) {
		register(name, item.id);
	}

	/** Copies of every stack registered under the name, in registration order. Empty if none. */
	public static List<ItemStack> getOres(String name) {
		List<ItemStack> ores = ORES.getOrDefault(name, Collections.emptyList());
		List<ItemStack> result = new ArrayList<>(ores.size());
		for (ItemStack ore : ores) {
			result.add(ore.copy());
		}
		return result;
	}

	/** Every name the stack (id and metadata) is registered under. Empty if none. */
	public static List<String> getOreNames(ItemStack stack) {
		List<String> names = new ArrayList<>();
		for (Map.Entry<String, List<ItemStack>> entry : ORES.entrySet()) {
			for (ItemStack ore : entry.getValue()) {
				if (ore.isItemEqual(stack)) {
					names.add(entry.getKey());
					break;
				}
			}
		}
		return names;
	}

	/**
	 * Repoints every entry at its content's new id after a world or server remap. Called by
	 * {@link IdRemap#apply} before {@code IdRemapCallback} fires. Stacks handed to listeners earlier are copies
	 * and are not touched: a listener that caches them must fix them itself.
	 */
	public static synchronized void remap(IdRemap remap) {
		for (List<ItemStack> ores : ORES.values()) {
			remap.fix(ores);
		}
	}

	/** Replays every existing entry to the listener, then calls it for each later registration. */
	public static void addListener(Listener listener) {
		LISTENERS.add(listener);
		for (Map.Entry<String, List<ItemStack>> entry : new LinkedHashMap<>(ORES).entrySet()) {
			for (ItemStack ore : List.copyOf(entry.getValue())) {
				listener.onOreRegistered(entry.getKey(), ore.copy());
			}
		}
	}
}
