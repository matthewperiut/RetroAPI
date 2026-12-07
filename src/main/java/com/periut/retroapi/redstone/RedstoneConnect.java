package com.periut.retroapi.redstone;

import net.minecraft.block.Block;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry of {@link RedstoneConnectable}s by block id. For a registered block, its answer replaces vanilla's
 * "does dust connect here" check (as Forge did); unregistered blocks keep vanilla behaviour.
 * Register from {@code initRetro()} only. Applied by {@code mixin.redstone.RedstoneWireConnectMixin}.
 */
public final class RedstoneConnect {
	private static final Map<Integer, RedstoneConnectable> CONNECTABLES = new HashMap<>();

	private RedstoneConnect() {
	}

	/** Registers the check for a block id. Throws if the id already has one. */
	public static void register(int blockId, RedstoneConnectable connectable) {
		if (connectable == null) {
			throw new IllegalArgumentException("Redstone connectable for block id " + blockId + " is null");
		}
		RedstoneConnectable old = CONNECTABLES.putIfAbsent(blockId, connectable);
		if (old != null) {
			throw new IllegalStateException("Block id " + blockId + " already has a redstone connectable: " + old);
		}
	}

	/** Registers the check for a block. Throws if the block already has one. */
	public static void register(Block block, RedstoneConnectable connectable) {
		register(block.id, connectable);
	}

	/** The check registered for a block id, or null if vanilla decides. */
	public static RedstoneConnectable get(int blockId) {
		return CONNECTABLES.get(blockId);
	}
}
