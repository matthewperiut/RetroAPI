package com.periut.retroapi.util;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Warns, once at startup, about items that behave differently with and without OSL's items module.
 *
 * <p>Players run the full OSL bundle, which includes {@code osl-items}. That module rewrites every
 * "is this item a block?" test in the item renderers, the held-item renderer, the third-person
 * renderer and the furnace fuel lookup from beta's {@code id < 256} to
 * {@code item instanceof BlockItem}, and takes the block from {@link BlockItem#blockId} rather than
 * from the item's own id. A development run without {@code osl-items} (most mod workspaces exclude
 * it) instead asks RetroAPI, which treats any item whose id has a block as that block. So two shapes
 * of item look right in development and wrong for players:
 * <ul>
 * <li>an item at a block's id that does not extend {@code BlockItem}: drawn as a 3D block in
 * development, as a flat sprite (from the wrong atlas, if its sprite is a terrain one) with OSL;</li>
 * <li>a {@code BlockItem} whose {@code blockId} is not its own id: drawn as its own id's block (or
 * flat) in development, as {@code blockId}'s block with OSL.</li>
 * </ul>
 * The fix is in the mod: make the block's item extend {@code BlockItem} (RetroAPI's
 * {@code RetroBlockAccess.register(id, factory)} already requires that).
 */
public final class OslParityCheck {
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI/OslParity");
	private static boolean ran;

	private OslParityCheck() {}

	/** Scans once; later calls do nothing. Safe from both entrypoints. */
	public static synchronized void runOnce() {
		if (ran) {
			return;
		}
		ran = true;
		try {
			scan();
		} catch (Throwable t) {
			LOGGER.debug("OSL parity scan failed", t);
		}
	}

	private static void scan() {
		int limit = Math.min(Block.BLOCKS.length, Item.ITEMS.length);
		int found = 0;
		// Vanilla's own block items (ids below 256) are what osl-items was written against; skip them.
		for (int id = 256; id < limit; id++) {
			Item item = Item.ITEMS[id];
			if (item == null || Block.BLOCKS[id] == null) {
				continue;
			}
			if (!(item instanceof BlockItem blockItem)) {
				found++;
				LOGGER.warn("Item {} ({}) sits at block {}'s id {} but does not extend BlockItem. With OSL's items "
						+ "module installed (every player install) it renders as a flat sprite, not as the block. "
						+ "Make it extend BlockItem.", describe(item), item.getClass().getName(),
					describe(Block.BLOCKS[id]), id);
			} else if (blockItem.blockId != id) {
				found++;
				LOGGER.warn("BlockItem {} ({}) at id {} places block {} ({}). With OSL's items module installed "
						+ "it renders as block {}; without it, as block {}.", describe(item), item.getClass().getName(),
					id, blockItem.blockId, describe(blockItem.blockId >= 0 && blockItem.blockId < Block.BLOCKS.length
						? Block.BLOCKS[blockItem.blockId] : null), blockItem.blockId, id);
			}
		}
		if (found > 0) {
			LOGGER.warn("{} item(s) will render differently for players than in a development run without "
				+ "osl-items; see above", found);
		}
	}

	private static String describe(Object content) {
		if (content == null) {
			return "<none>";
		}
		try {
			if (content instanceof Block block) {
				return block.getTranslationKey();
			}
			if (content instanceof Item item) {
				return item.getTranslationKey();
			}
		} catch (Throwable ignored) {
			// A translation key getter that throws must not stop the scan.
		}
		return content.toString();
	}
}
