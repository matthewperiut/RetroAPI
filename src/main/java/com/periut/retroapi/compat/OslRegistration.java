package com.periut.retroapi.compat;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.itemgroup.AutoItemGroups;
import com.periut.retroapi.register.block.RetroBlockAccess;
import com.periut.retroapi.register.item.RetroItemAccess;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.ornithemc.osl.blocks.api.BlockEvents;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.items.api.ItemEvents;
import net.ornithemc.osl.registries.api.RegistryEvents;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Routes OSL's block and item registration ({@code osl-blocks} / {@code osl-items}) through RetroAPI,
 * so a mod written against OSL gets RetroAPI's id management, world storage and StationAPI forwarding
 * exactly as if it had called {@code register(id)} itself. Only loaded when {@code osl-blocks} is.
 *
 * <p>OSL fires its register events from inside {@code Block.<clinit>} and then remaps numeric ids per
 * world; RetroAPI does both jobs itself, so the {@code mixin.osl} mixins mute OSL's own firing and its
 * block/item id sync, and {@link #fire()} runs the events once every mod has initialised.
 */
public final class OslRegistration {
	private OslRegistration() {}

	private static boolean firing;
	private static final Map<Block, NamespacedIdentifier> BLOCKS = new LinkedHashMap<>();
	/** Block items a mod registered itself, to use instead of RetroAPI's default {@code BlockItem}. */
	private static final Map<Block, BlockItem> BLOCK_ITEMS = new HashMap<>();

	public static void init() {
		// The start of OSL's registry bootstrap: after every mod's init, before OSL freezes.
		RegistryEvents.BOOTSTRAP_REGISTRIES.register(OslRegistration::fire);
	}

	private static void fire() {
		boolean stationApi = FabricLoader.getInstance().isModLoaded("stationapi");
		firing = true;
		try {
			BlockEvents.REGISTER_BLOCKS.invoker().run();
			if (FabricLoader.getInstance().isModLoaded("osl-items")) {
				ItemEvents.REGISTER_ITEMS.invoker().run();
				ItemEvents.REGISTER_BLOCK_ITEMS.invoker().run();
			}
		} finally {
			firing = false;
		}
		// Blocks last: RetroAPI registers a block together with its item, and the mod only says which
		// item that is during REGISTER_BLOCK_ITEMS.
		BLOCKS.forEach((block, id) -> {
			BlockItem own = BLOCK_ITEMS.get(block);
			if (own != null && !stationApi && own.id != block.id) {
				// RetroAPI keeps a block and its item on the same numeric id; OSL hands out a separate one.
				if (Item.ITEMS[own.id] == own) Item.ITEMS[own.id] = null;
				own.id = block.id;
				own.blockId = block.id;
				Item.ITEMS[block.id] = own;
			}
			((RetroBlockAccess) block).register(id, itemId -> own != null ? own : new BlockItem(itemId));
		});
		if (!BLOCKS.isEmpty() || registeredItems > 0) {
			RetroAPI.LOGGER.debug("Registered {} blocks and {} items from OSL through RetroAPI", BLOCKS.size(), registeredItems);
			AutoItemGroups.registerAll();
		}
		BLOCKS.clear();
		BLOCK_ITEMS.clear();
	}

	private static int registeredItems;

	/** Called from OSL's block registry for every block registered; ours are the ones {@link #fire()} asked for. */
	public static void block(NamespacedIdentifier id, Object block) {
		if (firing) BLOCKS.put((Block) block, id);
	}

	/** Called from OSL's item registry for every item registered. */
	public static void item(NamespacedIdentifier id, Object item) {
		if (!firing) return;
		if (item instanceof BlockItem blockItem && blockItem.blockId >= 0 && blockItem.blockId < Block.BLOCKS.length
			&& BLOCKS.containsKey(Block.BLOCKS[blockItem.blockId])) {
			BLOCK_ITEMS.put(Block.BLOCKS[blockItem.blockId], blockItem);
			return;
		}
		((RetroItemAccess) item).register(id);
		registeredItems++;
	}
}
