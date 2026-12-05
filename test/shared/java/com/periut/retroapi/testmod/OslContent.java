package com.periut.retroapi.testmod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.ornithemc.osl.blocks.api.BlockEvents;
import net.ornithemc.osl.blocks.api.BlockRegistry;
import net.ornithemc.osl.blocks.api.block.BlockExtension;
import net.ornithemc.osl.entrypoints.api.ModInitializer;
import net.ornithemc.osl.items.api.ItemEvents;
import net.ornithemc.osl.items.api.ItemRegistry;
import net.ornithemc.osl.items.api.item.ItemExtension;

/**
 * Content registered the way a mod that only knows OSL would: plain {@code init} entrypoint, OSL's
 * register events, OSL's auto-id sentinels. RetroAPI is expected to take it over - see the
 * {@code oslRegistration} smoke check.
 */
public class OslContent implements ModInitializer {
	public static Block BLOCK;
	public static Item ITEM;

	@Override
	public void init() {
		BlockEvents.REGISTER_BLOCKS.register(() -> BLOCK = BlockRegistry.register(TestMod.id("osl_block"),
			new Block(BlockExtension.AUTO_ASSIGN_ID, Material.STONE) {}));
		ItemEvents.REGISTER_ITEMS.register(() -> ITEM = ItemRegistry.register(TestMod.id("osl_item"),
			new Item(ItemExtension.AUTO_ASSIGN_ID) {}));
		ItemEvents.REGISTER_BLOCK_ITEMS.register(() -> ItemRegistry.register(BLOCK));
	}
}
