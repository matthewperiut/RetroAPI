package com.periut.retroapi.registry;

import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;

public class BlockRegistration {
	private final NamespacedIdentifier id;
	private final Block block;
	private final BlockItem blockItem;
	private final int placeholderId;

	public BlockRegistration(NamespacedIdentifier id, Block block, BlockItem blockItem) {
		this.id = id;
		this.block = block;
		this.blockItem = blockItem;
		this.placeholderId = block.id;
	}

	public NamespacedIdentifier getId() {
		return id;
	}

	public Block getBlock() {
		return block;
	}

	/** Under StationAPI its registry makes the item, after this object is made: found by the block's id then. */
	public BlockItem getBlockItem() {
		if (blockItem == null && block.id < Item.ITEMS.length && Item.ITEMS[block.id] instanceof BlockItem item) {
			return item;
		}
		return blockItem;
	}

	public int getPlaceholderId() {
		return placeholderId;
	}
}
