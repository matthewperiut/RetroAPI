package com.periut.retroapi.compat;

import com.periut.retroapi.dimension.TeleportationManager;
import net.minecraft.achievement.Achievement;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.List;
import java.util.function.IntFunction;

/**
 * Default {@link StationBridge} used when the {@code retroapi-stationapi} mod is absent. Every method is a
 * no-op, so {@link StationBridges#get()} never returns {@code null}.
 */
final class NoopStationBridge implements StationBridge {
	@Override public void registerBlock(String namespace, String path, Block block,
		IntFunction<BlockItem> itemFactory) {}
	@Override public void registerItem(String namespace, String path, Item item) {}
	@Override public void registerLangPath() {}
	@Override public void bindAchievement(Achievement achievement, String namespace, String path) {}
	@Override public int addTerrainTexture(String namespace, String path) { return -1; }
	@Override public int addItemTexture(String namespace, String path) { return -1; }
	@Override public void setItemTexture(Item item, String namespace, String path) {}
	@Override public void addShapedRecipe(ItemStack output, Object... recipe) {}
	@Override public void addShapelessRecipe(ItemStack output, Object... ingredients) {}
	@Override public void addSmeltingRecipe(int inputId, ItemStack output) {}
	@Override public void attachPortal(PlayerEntity player, TeleportationManager retroManager) {}
	@Override public List<String> dimensionIds() { return List.of(); }
	@Override public boolean switchDimension(PlayerEntity player, String identifier) { return false; }
	@Override public String dimensionIdentifier(int serialId) { return null; }
	@Override public List<String> itemIdentifiers() { return List.of(); }
	@Override public int itemId(String identifier) { return -1; }
	@Override public int blockId(String identifier) { return -1; }
	@Override public String itemIdentifier(Item item) { return null; }
	@Override public int sprintKeyCode() { return -1; }
}
