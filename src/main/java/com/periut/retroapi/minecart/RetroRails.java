package com.periut.retroapi.minecart;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.Block;

/**
 * Block ids that count as rails for vanilla's {@code RailBlock.isRail}. Vanilla accepts only the three
 * vanilla rail ids, so carts, minecart items and rail shaping ignore a modded rail unless it is registered here.
 * Call from {@code initRetro()}, after the block is registered; unregistered ids keep vanilla behaviour.
 *
 * <p>The block living at the id when {@link #register} is called is what is remembered, so the rail keeps
 * counting after RetroAPI moves it to another id (a world's saved id map, a server's table). Only an id with
 * no block behind it yet is remembered as a bare number.
 */
public final class RetroRails {
	private static final Set<Integer> IDS = ConcurrentHashMap.newKeySet();
	// Written only from initRetro (single thread), read every cart tick: no lock on the read path.
	private static final Set<Block> BLOCKS = Collections.newSetFromMap(new IdentityHashMap<>());

	private RetroRails() {}

	public static void register(int blockId) {
		Block block = blockId >= 0 && blockId < Block.BLOCKS.length ? Block.BLOCKS[blockId] : null;
		if (block != null) {
			BLOCKS.add(block);
		} else {
			IDS.add(blockId);
		}
	}

	public static boolean isRegistered(int blockId) {
		if (blockId >= 0 && blockId < Block.BLOCKS.length) {
			Block block = Block.BLOCKS[blockId];
			if (block != null && BLOCKS.contains(block)) {
				return true;
			}
		}
		return IDS.contains(blockId);
	}
}
