package net.minecraft.stat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.achievement.Achievements;
import net.minecraft.block.Block;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.CraftingRecipeManager;
import net.minecraft.recipe.SmeltingRecipeManager;

public class Stats {
	protected static Map<Integer, Stat> ID_TO_STAT = new HashMap<>();
	public static List<Stat> ALL_STATS = new ArrayList<>();
	public static List<Stat> GENERAL_STATS = new ArrayList<>();
	public static List<ItemOrBlockStat> ITEM_STATS = new ArrayList<>();
	public static List<ItemOrBlockStat> BLOCK_MINED_STATS = new ArrayList<>();
	public static Stat START_GAME = new SimpleStat(1000, I18n.getTranslation("stat.startGame")).localOnly().addStat();
	public static Stat CREATE_WORLD = new SimpleStat(1001, I18n.getTranslation("stat.createWorld")).localOnly().addStat();
	public static Stat LOAD_WORLD = new SimpleStat(1002, I18n.getTranslation("stat.loadWorld")).localOnly().addStat();
	public static Stat JOIN_MULTIPLAYER = new SimpleStat(1003, I18n.getTranslation("stat.joinMultiplayer")).localOnly().addStat();
	public static Stat LEAVE_GAME = new SimpleStat(1004, I18n.getTranslation("stat.leaveGame")).localOnly().addStat();
	public static Stat PLAY_ONE_MINUTE = new SimpleStat(1100, I18n.getTranslation("stat.playOneMinute"), Stat.TIME_PROVIDER).localOnly().addStat();
	public static Stat WALK_ONE_CM = new SimpleStat(2000, I18n.getTranslation("stat.walkOneCm"), Stat.DISTANCE_PROVIDER).localOnly().addStat();
	public static Stat SWIM_ONE_CM = new SimpleStat(2001, I18n.getTranslation("stat.swimOneCm"), Stat.DISTANCE_PROVIDER).localOnly().addStat();
	public static Stat FALL_ONE_CM = new SimpleStat(2002, I18n.getTranslation("stat.fallOneCm"), Stat.DISTANCE_PROVIDER).localOnly().addStat();
	public static Stat CLIMB_ONE_CM = new SimpleStat(2003, I18n.getTranslation("stat.climbOneCm"), Stat.DISTANCE_PROVIDER).localOnly().addStat();
	public static Stat FLY_ONE_CM = new SimpleStat(2004, I18n.getTranslation("stat.flyOneCm"), Stat.DISTANCE_PROVIDER).localOnly().addStat();
	public static Stat DIVE_ONE_CM = new SimpleStat(2005, I18n.getTranslation("stat.diveOneCm"), Stat.DISTANCE_PROVIDER).localOnly().addStat();
	public static Stat MINECART_ONE_CM = new SimpleStat(2006, I18n.getTranslation("stat.minecartOneCm"), Stat.DISTANCE_PROVIDER).localOnly().addStat();
	public static Stat BOAT_ONE_CM = new SimpleStat(2007, I18n.getTranslation("stat.boatOneCm"), Stat.DISTANCE_PROVIDER).localOnly().addStat();
	public static Stat PIG_ONE_CM = new SimpleStat(2008, I18n.getTranslation("stat.pigOneCm"), Stat.DISTANCE_PROVIDER).localOnly().addStat();
	public static Stat JUMP = new SimpleStat(2010, I18n.getTranslation("stat.jump")).localOnly().addStat();
	public static Stat DROP = new SimpleStat(2011, I18n.getTranslation("stat.drop")).localOnly().addStat();
	public static Stat DAMAGE_DEALT = new SimpleStat(2020, I18n.getTranslation("stat.damageDealt")).addStat();
	public static Stat DAMAGE_TAKEN = new SimpleStat(2021, I18n.getTranslation("stat.damageTaken")).addStat();
	public static Stat DEATHS = new SimpleStat(2022, I18n.getTranslation("stat.deaths")).addStat();
	public static Stat MOB_KILLS = new SimpleStat(2023, I18n.getTranslation("stat.mobKills")).addStat();
	public static Stat PLAYER_KILLS = new SimpleStat(2024, I18n.getTranslation("stat.playerKills")).addStat();
	public static Stat FISH_CAUGHT = new SimpleStat(2025, I18n.getTranslation("stat.fishCaught")).addStat();
	public static Stat[] MINE_BLOCK = initBlocksMined("stat.mineBlock", 16777216);
	public static Stat[] CRAFTED;
	public static Stat[] USED;
	public static Stat[] BROKEN;
	private static boolean hasBasicItemStatsInitialized = false;
	private static boolean hasExtendedItemStatsInitialized = false;

	public static void initialize() {
	}

	public static void initializeItemStats() {
		USED = initItemsUsedStats(USED, "stat.useItem", 16908288, 0, Block.BLOCKS.length);
		BROKEN = initializeBrokenItemStats(BROKEN, "stat.breakItem", 16973824, 0, Block.BLOCKS.length);
		hasBasicItemStatsInitialized = true;
		initializeCraftedItemStats();
	}

	public static void initializeExtendedItemStats() {
		USED = initItemsUsedStats(USED, "stat.useItem", 16908288, Block.BLOCKS.length, 32000);
		BROKEN = initializeBrokenItemStats(BROKEN, "stat.breakItem", 16973824, Block.BLOCKS.length, 32000);
		hasExtendedItemStatsInitialized = true;
		initializeCraftedItemStats();
	}

	public static void initializeCraftedItemStats() {
		if (hasBasicItemStatsInitialized && hasExtendedItemStatsInitialized) {
			HashSet hashSet = new HashSet();

			for (CraftingRecipe craftingRecipe : CraftingRecipeManager.getInstance().getRecipes()) {
				hashSet.add(craftingRecipe.getOutput().itemId);
			}

			for (ItemStack itemStack : SmeltingRecipeManager.getInstance().getRecipes().values()) {
				hashSet.add(itemStack.itemId);
			}

			CRAFTED = new Stat[32000];

			for (Integer integer : hashSet) {
				if (Item.ITEMS[integer] != null) {
					String string = I18n.getTranslation("stat.craftItem", Item.ITEMS[integer].getTranslatedName());
					CRAFTED[integer] = new ItemOrBlockStat(16842752 + integer, string, integer).addStat();
				}
			}

			linkAlternateBlockStats(CRAFTED);
		}
	}

	private static Stat[] initBlocksMined(String name, int id) {
		Stat[] stats = new Stat[256];

		for (int i = 0; i < 256; i++) {
			if (Block.BLOCKS[i] != null && Block.BLOCKS[i].isTrackingStatistics()) {
				String string = I18n.getTranslation(name, Block.BLOCKS[i].getTranslatedName());
				stats[i] = new ItemOrBlockStat(id + i, string, i).addStat();
				BLOCK_MINED_STATS.add((ItemOrBlockStat)stats[i]);
			}
		}

		linkAlternateBlockStats(stats);
		return stats;
	}

	private static Stat[] initItemsUsedStats(Stat[] stats, String name, int id, int minId, int maxId) {
		if (stats == null) {
			stats = new Stat[32000];
		}

		for (int i = minId; i < maxId; i++) {
			if (Item.ITEMS[i] != null) {
				String string = I18n.getTranslation(name, Item.ITEMS[i].getTranslatedName());
				stats[i] = new ItemOrBlockStat(id + i, string, i).addStat();
				if (i >= Block.BLOCKS.length) {
					ITEM_STATS.add((ItemOrBlockStat)stats[i]);
				}
			}
		}

		linkAlternateBlockStats(stats);
		return stats;
	}

	private static Stat[] initializeBrokenItemStats(Stat[] statsArray, String translationKey, int offset, int start, int end) {
		if (statsArray == null) {
			statsArray = new Stat[32000];
		}

		for (int i = start; i < end; i++) {
			if (Item.ITEMS[i] != null && Item.ITEMS[i].isDamageable()) {
				String string = I18n.getTranslation(translationKey, Item.ITEMS[i].getTranslatedName());
				statsArray[i] = new ItemOrBlockStat(offset + i, string, i).addStat();
			}
		}

		linkAlternateBlockStats(statsArray);
		return statsArray;
	}

	private static void linkAlternateBlockStats(Stat[] statsArray) {
		linkBlocks(statsArray, Block.WATER.id, Block.FLOWING_WATER.id);
		linkBlocks(statsArray, Block.LAVA.id, Block.LAVA.id);
		linkBlocks(statsArray, Block.JACK_O_LANTERN.id, Block.PUMPKIN.id);
		linkBlocks(statsArray, Block.LIT_FURNACE.id, Block.FURNACE.id);
		linkBlocks(statsArray, Block.LIT_REDSTONE_ORE.id, Block.REDSTONE_ORE.id);
		linkBlocks(statsArray, Block.POWERED_REPEATER.id, Block.REPEATER.id);
		linkBlocks(statsArray, Block.LIT_REDSTONE_TORCH.id, Block.REDSTONE_TORCH.id);
		linkBlocks(statsArray, Block.RED_MUSHROOM.id, Block.BROWN_MUSHROOM.id);
		linkBlocks(statsArray, Block.DOUBLE_SLAB.id, Block.SLAB.id);
		linkBlocks(statsArray, Block.GRASS_BLOCK.id, Block.DIRT.id);
		linkBlocks(statsArray, Block.FARMLAND.id, Block.DIRT.id);
	}

	private static void linkBlocks(Stat[] statsArray, int sourceId, int targetId) {
		if (statsArray[sourceId] != null && statsArray[targetId] == null) {
			statsArray[targetId] = statsArray[sourceId];
		} else {
			ALL_STATS.remove(statsArray[sourceId]);
			BLOCK_MINED_STATS.remove(statsArray[sourceId]);
			GENERAL_STATS.remove(statsArray[sourceId]);
			statsArray[sourceId] = statsArray[targetId];
		}
	}

	@Environment(EnvType.CLIENT)
	public static Stat getStatById(int id) {
		return ID_TO_STAT.get(id);
	}

	static {
		Achievements.initialize();
	}
}
