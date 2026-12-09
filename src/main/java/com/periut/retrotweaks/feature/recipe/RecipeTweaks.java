package com.periut.retrotweaks.feature.recipe;

import com.periut.retroapi.register.recipe.RetroRecipes;
import com.periut.retrotweaks.RetroTweaks;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.fishing.Fishing;
import com.periut.retrotweaks.mixin.recipe.CraftingRecipeManagerAccessor;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.CraftingRecipeManager;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.ShapelessRecipe;
import net.minecraft.recipe.SmeltingRecipeManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * All crafting and smelting changes, merged from MostlyModernRecipes, NowObtainableRecipes,
 * GameplayEssentials, AnnoyanceFix and UniTweaks.
 *
 * <p>Installed from {@code CraftingRecipeManager}'s constructor, right after vanilla has filled and
 * sorted its list - the one moment that is correct on every setup.
 *
 * <p>Vanilla's list is kept, so {@link #apply()} can be called again whenever the config changes -
 * it restores vanilla and re-applies from scratch, which is why no recipe option needs a restart.
 *
 * <p>Recipes OTHER mods register must survive that rebuild: the first {@code apply()} runs before any
 * mod has registered, and the config load calls it again afterwards. So anything in the live tables
 * that is neither vanilla's nor ours ({@link #OURS}, {@link #OUR_SMELTING}) is carried across.
 *
 * <p>Where the source mods appended a competing recipe and relied on sort order to make theirs win,
 * this edits the vanilla recipe in place instead, so the result does not depend on sort order and
 * cannot be shadowed by a mod that sorts the list again afterwards.
 */
public final class RecipeTweaks {

	private RecipeTweaks() {}

	/**
	 * Vanilla's recipe list exactly as it was built, kept so the tweaks can be undone and redone
	 * without a restart. Recipe objects are shared with the live list, so output counts changed in
	 * place are restored from {@link #PRISTINE_OUTPUTS} rather than from here.
	 */
	private static List<CraftingRecipe> pristineRecipes;

	/** Output stack counts as vanilla built them, by recipe identity. */
	private static final Map<CraftingRecipe, Integer> PRISTINE_OUTPUTS = new IdentityHashMap<>();

	/**
	 * {@link SmeltingRecipeManager}'s furnace recipes exactly as its constructor built them, so the
	 * smelting additions can be undone like the crafting side: see {@link #restoreSmelting()}.
	 */
	// Raw keys and values: StationAPI swaps the furnace map's Integer keys for its own key type.
	private static Map<Object, Object> pristineSmelting;

	private static CraftingRecipeManager manager;

	/** Vanilla's recipes and every recipe the last {@link #apply()} produced, by identity. */
	private static final Set<CraftingRecipe> OURS = Collections.newSetFromMap(new IdentityHashMap<>());

	/** Furnace outputs the last {@link #apply()} added, by identity. */
	private static final Set<Object> OUR_SMELTING = Collections.newSetFromMap(new IdentityHashMap<>());

	/** Called once, from the recipe manager's constructor. */
	public static void install(CraftingRecipeManager recipeManager) {
		manager = recipeManager;
		// The recipe manager is built after Block and Item, so this is the earliest safe point.
		StackSizes.markReady();
		pristineRecipes = new ArrayList<>(recipeManager.getRecipes());
		for (CraftingRecipe recipe : pristineRecipes) {
			ItemStack output = recipe.getOutput();
			if (output != null) PRISTINE_OUTPUTS.put(recipe, output.count);
		}
		// Taken before apply() below can add anything, and before any mod registers: the vanilla state.
		pristineSmelting = new HashMap<>(smeltingMap());
		OURS.addAll(pristineRecipes);
		apply();
	}

	/**
	 * Rebuilds the recipe list from the config. Safe to call at any time - the config screen calls
	 * it on save - because it always starts from vanilla rather than layering onto what is there.
	 */
	public static void apply() {
		if (manager == null) return; // recipes have not been built yet; install() will call us

		List<CraftingRecipe> recipes = manager.getRecipes();
		// Whatever another mod registered: not vanilla's, not produced by the previous apply().
		List<CraftingRecipe> foreign = new ArrayList<>();
		for (CraftingRecipe recipe : recipes) {
			if (!OURS.contains(recipe)) foreign.add(recipe);
		}
		recipes.clear();
		recipes.addAll(pristineRecipes);
		for (CraftingRecipe recipe : pristineRecipes) {
			ItemStack output = recipe.getOutput();
			Integer count = PRISTINE_OUTPUTS.get(recipe);
			if (output != null && count != null) output.count = count;
		}
		restoreSmelting();
		Set<Object> smeltingBefore = Collections.newSetFromMap(new IdentityHashMap<>());
		smeltingBefore.addAll(smeltingMap().values());

		// Companion fix for Config.EQUIPMENT.bowsHaveDurability, not gated behind enableRecipes below:
		// once bows can wear, a worn bow must still craft a dispenser, whether or not the discretionary
		// recipe tweaks are switched on.
		equipmentRecipes(recipes);
		// Also not gated behind enableRecipes: the non-vanilla fish smelt as unconditionally as
		// vanilla's RAW_FISH -> COOKED_FISH does.
		// FISHINFOODTWEAKS DISABLED - re-enable by uncommenting. fishRecipes() is already a no-op while the fish
		// are unregistered.
		// fishRecipes();

		if (Config.RECIPES.enableRecipes) {
			CraftingRecipeManagerAccessor access = (CraftingRecipeManagerAccessor) manager;
			modernRecipes(recipes, access);
			tweakedRecipes(recipes, access);
			obtainableRecipes(access);
			smelting();
		} else {
			RetroTweaks.LOGGER.debug("Recipe tweaks are switched off; vanilla recipes restored.");
		}

		OURS.clear();
		OURS.addAll(recipes);
		for (Object output : smeltingMap().values()) {
			if (!smeltingBefore.contains(output)) OUR_SMELTING.add(output);
		}
		if (!foreign.isEmpty()) {
			recipes.addAll(foreign);
			// They were sorted into place when registered; put them back there (a no-op under
			// StationAPI, which owns the ordering).
			RetroRecipes.sortCraftingRecipes();
		}
		// The list was rebuilt from vanilla's recipes: drop again whatever mods removed through RetroRecipes.
		RetroRecipes.applyRemovals();
	}

	// ---------------------------------------------------------------- equipment

	/**
	 * From MiscTweaks' {@code RecipeListener}. {@code ShapedRecipe.matches()} requires an exact
	 * damage match unless the ingredient's damage is -1, and vanilla's dispenser recipe pins the bow
	 * to damage 0 - so once {@link Config.Equipment#bowsHaveDurability} lets bows wear, a used bow
	 * could not craft a dispenser. Rebuilt here with a wildcard (damage -1) bow ingredient.
	 */
	private static void equipmentRecipes(List<CraftingRecipe> recipes) {
		if (Config.EQUIPMENT.bowsHaveDurability) {
			replace(recipes, Block.DISPENSER.id, shaped(3, 3, new ItemStack(Block.DISPENSER, 1),
				new ItemStack(Block.COBBLESTONE, 1), new ItemStack(Block.COBBLESTONE, 1), new ItemStack(Block.COBBLESTONE, 1),
				new ItemStack(Block.COBBLESTONE, 1), new ItemStack(Item.BOW, 1, -1), new ItemStack(Block.COBBLESTONE, 1),
				new ItemStack(Block.COBBLESTONE, 1), new ItemStack(Item.REDSTONE, 1), new ItemStack(Block.COBBLESTONE, 1)));
		}
	}

	/**
	 * Furnace recipes for the four non-vanilla fish species (see {@code Fishing}), raw -> cooked. A
	 * no-op until the items are registered; re-added on every {@link #apply()} because
	 * {@link #restoreSmelting()} has just cleared the live table.
	 */
	private static void fishRecipes() {
		if (!Fishing.nonVanillaFishAvailable()) return;
		SmeltingRecipeManager smelting = SmeltingRecipeManager.getInstance();
		for (int i = 0; i < Fishing.RAW.length; i++) {
			smelting.addRecipe(Fishing.RAW[i].id, new ItemStack(Fishing.COOKED[i]));
		}
	}

	// ---------------------------------------------------------------- modern

	private static void modernRecipes(List<CraftingRecipe> recipes, CraftingRecipeManagerAccessor access) {
		Config.ModernRecipes modern = Config.RECIPES.modern;

		if (modern.shapelessFlintAndSteel) {
			access.retrotweaks$addShapeless(new ItemStack(Item.FLINT_AND_STEEL, 1), Item.FLINT, Item.IRON_INGOT);
		}
		if (modern.shapelessMushroomStew) {
			access.retrotweaks$addShapeless(new ItemStack(Item.MUSHROOM_STEW, 1), Item.BOWL, Block.BROWN_MUSHROOM, Block.RED_MUSHROOM);
		}
		if (modern.shapelessChestMinecart) {
			access.retrotweaks$addShapeless(new ItemStack(Item.CHEST_MINECART, 1), Item.MINECART, Block.CHEST);
		}
		if (modern.shapelessFurnaceMinecart) {
			access.retrotweaks$addShapeless(new ItemStack(Item.FURNACE_MINECART, 1), Item.MINECART, Block.FURNACE);
		}
		if (modern.shapelessStickyPiston) {
			access.retrotweaks$addShapeless(new ItemStack(Block.STICKY_PISTON, 1), Block.PISTON, Item.SLIMEBALL);
		}

		if (modern.booksRequireLeather) {
			// Vanilla is three paper in a column. Modern is shapeless with a leather cover.
			replace(recipes, Item.BOOK.id, shapeless(new ItemStack(Item.BOOK, 1),
				new ItemStack(Item.PAPER), new ItemStack(Item.PAPER), new ItemStack(Item.PAPER), new ItemStack(Item.LEATHER)));
		}

		if (modern.woolRedyeing) {
			// Any wool plus a dye becomes that dye's colour. Dye metadata counts down from 15 as
			// wool metadata counts up from 0, which is why the two indices are mirrored.
			for (int colour = 0; colour < 16; colour++) {
				access.retrotweaks$addShapeless(
					new ItemStack(Block.WOOL, 1, colour),
					new ItemStack(Block.WOOL, 1, -1),
					new ItemStack(Item.DYE, 1, 15 - colour));
			}
		}

		if (modern.sixSlabsPerCraft) {
			setOutputCount(recipes, Block.SLAB.id, 6);
		}
		if (modern.threeLaddersPerCraft) {
			setOutputCount(recipes, Block.LADDER.id, 3);
		}
		if (modern.threeSignsPerCraft) {
			setOutputCount(recipes, Item.SIGN.id, 3);
		}
		if (modern.threeDoorsPerCraft) {
			setOutputCount(recipes, Item.WOODEN_DOOR.id, 3);
			setOutputCount(recipes, Item.IRON_DOOR.id, 3);
		}

		if (modern.oneStonePerButton) {
			replace(recipes, Block.BUTTON.id, shapeless(new ItemStack(Block.BUTTON, 1), new ItemStack(Block.STONE, 1, -1)));
		}

		if (modern.modernFenceRecipe) {
			// Vanilla: six sticks for two fences. Modern: four planks and two sticks for three.
			replace(recipes, Block.FENCE.id, shaped(3, 2, new ItemStack(Block.FENCE, 3),
				new ItemStack(Block.PLANKS, 1, -1), new ItemStack(Item.STICK), new ItemStack(Block.PLANKS, 1, -1),
				new ItemStack(Block.PLANKS, 1, -1), new ItemStack(Item.STICK), new ItemStack(Block.PLANKS, 1, -1)));
		}

		if (modern.snowLayerRecipe) {
			access.retrotweaks$addShaped(new ItemStack(Block.SNOW, 6), "###", '#', Block.SNOW_BLOCK);
		}

		if (modern.modernGoldenApple) {
			// Vanilla surrounds the apple with eight gold BLOCKS, modern uses eight ingots.
			replace(recipes, Item.GOLDEN_APPLE.id, shaped(3, 3, new ItemStack(Item.GOLDEN_APPLE, 1),
				gold(), gold(), gold(),
				gold(), new ItemStack(Item.APPLE), gold(),
				gold(), gold(), gold()));
		}
	}

	private static ItemStack gold() {
		return new ItemStack(Item.GOLD_INGOT);
	}

	// ---------------------------------------------------------------- tweaked

	private static void tweakedRecipes(List<CraftingRecipe> recipes, CraftingRecipeManagerAccessor access) {
		Config.TweakedRecipes tweaked = Config.RECIPES.tweaked;

		if (tweaked.shapelessJackOLantern) {
			access.retrotweaks$addShapeless(new ItemStack(Block.JACK_O_LANTERN, 1), Block.PUMPKIN, Block.TORCH);
		}
		if (tweaked.stairsPerCraft != 4) {
			setOutputCount(recipes, Block.WOODEN_STAIRS.id, tweaked.stairsPerCraft);
			setOutputCount(recipes, Block.COBBLESTONE_STAIRS.id, tweaked.stairsPerCraft);
		}
		if (tweaked.trapdoorsPerCraft != 2) {
			setOutputCount(recipes, Block.TRAPDOOR.id, tweaked.trapdoorsPerCraft);
		}
	}

	// ---------------------------------------------------------------- obtainable

	private static void obtainableRecipes(CraftingRecipeManagerAccessor access) {
		Config.ObtainableRecipes obtainable = Config.RECIPES.obtainable;

		if (obtainable.cobweb) {
			access.retrotweaks$addShaped(new ItemStack(Block.COBWEB, 1), "X X", " X ", "X X", 'X', Item.STRING);
		}
		if (obtainable.coalOre) {
			access.retrotweaks$addShaped(new ItemStack(Block.COAL_ORE, 1), "XXX", "XYX", "XXX", 'X', Block.STONE, 'Y', Item.COAL);
		}
		if (obtainable.ironOre) {
			access.retrotweaks$addShaped(new ItemStack(Block.IRON_ORE, 1), "XXX", "XYX", "XXX", 'X', Block.STONE, 'Y', Item.IRON_INGOT);
		}
		if (obtainable.goldOre) {
			access.retrotweaks$addShaped(new ItemStack(Block.GOLD_ORE, 1), "XXX", "XYX", "XXX", 'X', Block.STONE, 'Y', Item.GOLD_INGOT);
		}
		if (obtainable.diamondOre) {
			access.retrotweaks$addShaped(new ItemStack(Block.DIAMOND_ORE, 1), "XXX", "XYX", "XXX", 'X', Block.STONE, 'Y', Item.DIAMOND);
		}
		if (obtainable.redstoneOre) {
			access.retrotweaks$addShaped(new ItemStack(Block.REDSTONE_ORE, 1), "XYX", "YYY", "XYX", 'X', Block.STONE, 'Y', Item.REDSTONE);
		}
		if (obtainable.lapisOre) {
			access.retrotweaks$addShaped(new ItemStack(Block.LAPIS_ORE, 1), "XYX", "YYY", "XYX", 'X', Block.STONE, 'Y', new ItemStack(Item.DYE, 1, 4));
		}
		if (obtainable.sponge) {
			access.retrotweaks$addShaped(new ItemStack(Block.SPONGE, 1), "XYX", "YZY", "XYX",
				'X', Item.SLIMEBALL, 'Y', new ItemStack(Block.WOOL, 1, 4), 'Z', Item.BUCKET);
		}
		if (obtainable.doubleSlab) {
			access.retrotweaks$addShaped(new ItemStack(Block.DOUBLE_SLAB, 1), "X", "X", 'X', new ItemStack(Block.SLAB, 1, -1));
			access.retrotweaks$addShapeless(new ItemStack(Block.SLAB, 2), new ItemStack(Block.DOUBLE_SLAB, 1, -1));
		}
		if (obtainable.apple) {
			access.retrotweaks$addShapeless(new ItemStack(Item.APPLE, 1),
				Item.SUGAR, Item.SEEDS, new ItemStack(Item.DYE, 1, 1), Block.SAPLING);
		}
		if (obtainable.deadBush) {
			access.retrotweaks$addShapeless(new ItemStack(Block.DEAD_BUSH, 1), Block.SAPLING, Block.FIRE);
		}
		if (obtainable.fire) {
			access.retrotweaks$addShapeless(new ItemStack(Block.FIRE, 3), Item.FLINT_AND_STEEL);
		}
		if (obtainable.grass) {
			access.retrotweaks$addShapeless(new ItemStack(Block.GRASS_BLOCK, 1), Block.DIRT, Item.SEEDS);
		}
		if (obtainable.ice) {
			// One recipe per batch size so a full grid is not wasted on a single block of ice.
			for (int batch = 1; batch <= 3; batch++) {
				Object[] ingredients = new Object[batch * 3];
				for (int i = 0; i < batch; i++) {
					ingredients[i * 3] = Item.WATER_BUCKET;
					ingredients[i * 3 + 1] = Block.SNOW_BLOCK;
					ingredients[i * 3 + 2] = Block.SNOW_BLOCK;
				}
				access.retrotweaks$addShapeless(new ItemStack(Block.ICE, batch), ingredients);
			}
		}
	}

	/**
	 * Resets the furnace's live recipe map to the {@link #pristineSmelting} snapshot plus whatever other
	 * mods added, so turning an ore option (or the whole recipes toggle) off removes its smelting recipe.
	 */
	private static void restoreSmelting() {
		Map<Object, Object> recipes = smeltingMap();
		// Keep what another mod registered: an output that is neither vanilla's for that input nor ours.
		Map<Object, Object> foreign = new HashMap<>();
		for (Map.Entry<Object, Object> entry : recipes.entrySet()) {
			Object output = entry.getValue();
			if (output != pristineSmelting.get(entry.getKey()) && !OUR_SMELTING.contains(output)) {
				foreign.put(entry.getKey(), output);
			}
		}
		OUR_SMELTING.clear();
		recipes.clear();
		recipes.putAll(pristineSmelting);
		recipes.putAll(foreign);
	}

	@SuppressWarnings("unchecked")
	private static Map<Object, Object> smeltingMap() {
		return (Map<Object, Object>) (Map<?, ?>) SmeltingRecipeManager.getInstance().getRecipes();
	}

	private static void smelting() {
		Config.ObtainableRecipes obtainable = Config.RECIPES.obtainable;
		SmeltingRecipeManager smelting = SmeltingRecipeManager.getInstance();
		// The three ores vanilla never taught the furnace about, added only when their craftable
		// counterpart is on - otherwise the recipe would exist for a block nothing can produce.
		if (obtainable.coalOre) smelting.addRecipe(Block.COAL_ORE.id, new ItemStack(Item.COAL, 1));
		if (obtainable.redstoneOre) smelting.addRecipe(Block.REDSTONE_ORE.id, new ItemStack(Item.REDSTONE, 1));
		if (obtainable.lapisOre) smelting.addRecipe(Block.LAPIS_ORE.id, new ItemStack(Item.DYE, 1, 4));
	}

	// ---------------------------------------------------------------- list helpers

	/**
	 * Changes how many a recipe produces, for every recipe producing that id.
	 *
	 * <p>Mutating the output stack works because vanilla's {@code craft} reads the count off it
	 * every time (shaped) or copies it (shapeless), and it leaves the recipe's position in the list
	 * alone, so nothing else about crafting shifts.
	 */
	private static void setOutputCount(List<CraftingRecipe> recipes, int itemId, int count) {
		for (CraftingRecipe recipe : recipes) {
			ItemStack output = recipe.getOutput();
			if (output != null && output.itemId == itemId) output.count = count;
		}
	}

	/** Swaps the first recipe producing {@code itemId} for a different one, keeping its position. */
	private static void replace(List<CraftingRecipe> recipes, int itemId, CraftingRecipe replacement) {
		for (int i = 0; i < recipes.size(); i++) {
			ItemStack output = recipes.get(i).getOutput();
			if (output != null && output.itemId == itemId) {
				recipes.set(i, replacement);
				return;
			}
		}
		// Another mod already replaced or removed it; adding ours keeps the feature working.
		recipes.add(replacement);
	}

	private static ShapedRecipe shaped(int width, int height, ItemStack output, ItemStack... input) {
		return new ShapedRecipe(width, height, input, output);
	}

	private static ShapelessRecipe shapeless(ItemStack output, ItemStack... input) {
		return new ShapelessRecipe(output, new ArrayList<>(List.of(input)));
	}
}
