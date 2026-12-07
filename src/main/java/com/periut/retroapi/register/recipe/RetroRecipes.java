package com.periut.retroapi.register.recipe;

import com.periut.retroapi.compat.StationBridges;
import com.periut.retroapi.event.FuelLookup;
import com.periut.retroapi.mixin.recipe.CraftingManagerAccessor;
import com.periut.retroapi.mixin.recipe.FurnaceFuelAccessor;
import com.periut.retroapi.mixin.recipe.SmeltingManagerAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.CraftingRecipeManager;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.ShapelessRecipe;
import net.minecraft.recipe.SmeltingRecipeManager;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.periut.retroapi.registry.IdRemap;

/**
 * Public crafting/smelting/fuel registration API.
 *
 * <h2>Wildcard (any-metadata) policy</h2>
 * A bare {@link Block} or {@link Item} ingredient is treated as a <b>WILDCARD</b>
 * (damage {@code -1}): it matches an input stack of any metadata/damage. To match a
 * <b>specific</b> metadata, pass a full {@link ItemStack} (e.g.
 * {@code new ItemStack(Block.WOOL, 1, 14)}), which matches exactly. This deliberately
 * standardizes on {@code -1} for both shaped and shapeless (StationAPI inconsistently
 * uses {@code 0} for shapeless bare ingredients); it matches modder intent (most bare
 * ingredients want "any metadata") and is safe because metadata-specific recipes always
 * pass full {@code ItemStack}s.
 */
public final class RetroRecipes {

	private static final Map<Integer, Integer> FUEL_MAP = new HashMap<>();

	private RetroRecipes() {}

	private static boolean hasStationAPI() {
		return FabricLoader.getInstance().isModLoaded("stationapi");
	}

	/**
	 * Resolves an ingredient object to an {@link ItemStack}.
	 * <ul>
	 *   <li>{@link ItemStack} -> used as-is (exact metadata, a copy so callers' stacks aren't mutated)</li>
	 *   <li>bare {@link Item} -> wildcard damage {@code -1} (matches any metadata)</li>
	 *   <li>bare {@link Block} -> wildcard damage {@code -1} (matches any metadata)</li>
	 * </ul>
	 */
	private static ItemStack resolveIngredient(Object o) {
		if (o instanceof ItemStack stack) return stack.copy();      // exact metadata
		if (o instanceof Item item)       return new ItemStack(item, 1, -1);  // WILDCARD damage
		if (o instanceof Block block)     return new ItemStack(block, 1, -1); // WILDCARD damage
		throw new IllegalArgumentException("Invalid ingredient type: " + (o == null ? "null" : o.getClass()));
	}

	/**
	 * Adds a shaped crafting recipe.
	 *
	 * @param output  the result item stack
	 * @param recipe  alternating pattern strings and char-to-ingredient mappings.
	 *                Ingredients can be {@link ItemStack} (exact metadata), {@link Item}, or {@link Block} (wildcard).
	 */
	public static void addShaped(ItemStack output, Object... recipe) {
		if (hasStationAPI()) {
			// Delegate to StationAPI's CraftingRegistry so RetroAPI and StationAPI never
			// double-register or use conflicting recipe classes.
			StationBridges.get().addShapedRecipe(output, recipe);
			return;
		}

		// Parse pattern strings
		String pattern = "";
		int idx = 0;
		int width = 0;
		int height = 0;

		while (idx < recipe.length && recipe[idx] instanceof String row) {
			pattern += row;
			width = row.length();
			height++;
			idx++;
		}

		// Parse character-to-ingredient mappings
		Map<Character, ItemStack> charMap = new HashMap<>();
		while (idx < recipe.length) {
			char c = (Character) recipe[idx];
			idx++;
			charMap.put(c, resolveIngredient(recipe[idx]));
			idx++;
		}

		// Build ItemStack ingredient grid (null = empty cell)
		ItemStack[] ingredients = new ItemStack[width * height];
		for (int i = 0; i < pattern.length(); i++) {
			char c = pattern.charAt(i);
			ingredients[i] = (c == ' ') ? null : charMap.get(c);
		}

		getCraftingRecipes().add(new RetroShapedRecipe(width, height, ingredients, output));
	}

	/**
	 * Adds a shapeless crafting recipe.
	 *
	 * @param output      the result item stack
	 * @param ingredients the ingredients ({@link ItemStack} exact, or {@link Item}/{@link Block} wildcard)
	 */
	public static void addShapeless(ItemStack output, Object... ingredients) {
		if (hasStationAPI()) {
			StationBridges.get().addShapelessRecipe(output, ingredients);
			return;
		}

		ItemStack[] stacks = new ItemStack[ingredients.length];
		for (int i = 0; i < ingredients.length; i++) {
			stacks[i] = resolveIngredient(ingredients[i]);
		}

		getCraftingRecipes().add(new RetroShapelessRecipe(output, stacks));
	}

	/**
	 * Re-sorts the crafting recipe list so shaped recipes take precedence over shapeless
	 * recipes (and larger recipes over smaller), treating RetroAPI's own recipe classes
	 * like their vanilla counterparts.
	 *
	 * <p>Vanilla sorts once at {@code CraftingRecipeManager.<init>} with {@code instanceof
	 * ShapedRecipe}/{@code ShapelessRecipe} checks; {@link RetroShapedRecipe}/{@link RetroShapelessRecipe}
	 * are neither, so the list is re-sorted here, after registration, with a RetroAPI-aware
	 * comparator that reproduces vanilla's ordering.</p>
	 */
	public static void sortCraftingRecipes() {
		if (hasStationAPI()) return; // StationAPI owns sorting when present
		getCraftingRecipes().sort(RETRO_RECIPE_COMPARATOR);
	}

	/**
	 * Reproduces vanilla {@code CraftingRecipeManager}'s inner comparator: shaped-like
	 * recipes sort before shapeless-like recipes; otherwise larger size sorts first.
	 * Treats {@link RetroShapedRecipe} like {@link ShapedRecipe} and
	 * {@link RetroShapelessRecipe} like {@link ShapelessRecipe}.
	 */
	// A three-rank order (shaped, shapeless, anything else), then larger size first. The earlier
	// two-way check fell through to a size compare for recipe types that are neither, which made
	// the comparator non-transitive and made TimSort throw "Comparison method violates its general
	// contract". Ranking the third kind explicitly keeps the order total; vanilla never sees them.
	private static final Comparator<CraftingRecipe> RETRO_RECIPE_COMPARATOR = (a, b) -> {
		int byRank = Integer.compare(recipeRank(a), recipeRank(b));
		if (byRank != 0) return byRank;
		return Integer.compare(b.getSize(), a.getSize());
	};

	private static int recipeRank(CraftingRecipe r) {
		if (isShaped(r)) return 0;
		if (isShapeless(r)) return 1;
		return 2;
	}

	private static boolean isShaped(CraftingRecipe r) {
		return r instanceof ShapedRecipe || r instanceof RetroShapedRecipe;
	}

	private static boolean isShapeless(CraftingRecipe r) {
		return r instanceof ShapelessRecipe || r instanceof RetroShapelessRecipe;
	}

	/**
	 * Removes every crafting recipe whose output is item-equal (same id + metadata) to the
	 * given stack. Optional parity helper; no-op under StationAPI (StationAPI exposes no
	 * removal API beyond direct list access). Returns the number of recipes removed.
	 */
	public static int removeRecipe(ItemStack output) {
		if (hasStationAPI()) return 0;
		List<CraftingRecipe> recipes = getCraftingRecipes();
		int before = recipes.size();
		recipes.removeIf(r -> {
			ItemStack result = r.getOutput();
			return result != null && result.isItemEqual(output);
		});
		return before - recipes.size();
	}

	@SuppressWarnings("unchecked")
	private static List<CraftingRecipe> getCraftingRecipes() {
		return ((CraftingManagerAccessor) CraftingRecipeManager.getInstance()).retroapi$getRecipes();
	}

	/**
	 * Adds a smelting recipe.
	 *
	 * @param inputId the raw block/item ID of the input
	 * @param output  the result item stack
	 */
	public static void addSmelting(int inputId, ItemStack output) {
		if (hasStationAPI()) {
			StationBridges.get().addSmeltingRecipe(inputId, output);
			return;
		}
		((SmeltingManagerAccessor) SmeltingRecipeManager.getInstance()).retroapi$getRecipes().put(inputId, output);
	}

	/**
	 * Registers a fuel item with a burn time in ticks (200 ticks = 1 item smelted).
	 * Wired into the furnace via {@code FurnaceBlockEntityMixin} (with and without StationAPI).
	 *
	 * @param itemId   the item ID
	 * @param burnTime burn time in ticks
	 */
	public static void addFuel(int itemId, int burnTime) {
		FUEL_MAP.put(itemId, burnTime);
	}

	/**
	 * Gets the fuel burn time for an item, or 0 if not a registered fuel.
	 */
	public static int getFuelTime(int itemId) {
		return FUEL_MAP.getOrDefault(itemId, 0);
	}

	/**
	 * Burn time for a stack from RetroAPI's fuel sources: the static {@link #addFuel} table first, then
	 * {@link com.periut.retroapi.event.FuelLookup} listeners (first positive answer). Returns 0 if
	 * neither knows the stack, so the caller falls through to vanilla.
	 */
	public static int getFuelTime(ItemStack stack) {
		if (stack == null) return 0;
		int time = getFuelTime(stack.getItem().id);
		return time > 0 ? time : FuelLookup.EVENT.invoker().getFuelTime(stack);
	}

	/**
	 * Returns true if the given item ID has a registered fuel time.
	 */
	public static boolean isFuel(int itemId) {
		return FUEL_MAP.containsKey(itemId);
	}

	/**
	 * Repoints fuel entries at their post-remap item ids. Called by
	 * {@link com.periut.retroapi.registry.IdRemap#apply()}; a fuel registered at init would otherwise
	 * keep burning whatever ends up in the old id's slot (usually nothing).
	 */
	public static void remapFuelIds(IdRemap remap) {
		if (FUEL_MAP.isEmpty()) return;
		Map<Integer, Integer> rebuilt = new HashMap<>();
		for (Map.Entry<Integer, Integer> entry : FUEL_MAP.entrySet()) {
			rebuilt.put(remap.map(entry.getKey()), entry.getValue());
		}
		FUEL_MAP.clear();
		FUEL_MAP.putAll(rebuilt);
	}

	/** Probe instance used only to consult the furnace's (possibly mixin-extended) fuel table. */
	private static FurnaceBlockEntity fuelProbe;

	/**
	 * Gets the burn time in ticks for a stack from the FULL fuel table, vanilla's fuels plus
	 * anything injected into the furnace ({@link #addFuel} on the RetroAPI path, StationAPI's
	 * registrations when it is present). Returns 0 if the stack is not fuel.
	 *
	 * <p>Use this for custom machines that should "burn whatever a furnace burns"
	 * (e.g. a freezer/grinder with a fuel slot), instead of mixin-ing the furnace yourself.</p>
	 */
	public static int getTotalFuelTime(ItemStack stack) {
		if (stack == null) {
			return 0;
		}
		if (fuelProbe == null) {
			fuelProbe = new FurnaceBlockEntity();
		}
		int vanilla = ((FurnaceFuelAccessor) fuelProbe).retroapi$getFuelTime(stack);
		// Redundant when FurnaceBlockEntityMixin applied (it already consults these); kept as a safety net.
		return Math.max(vanilla, getFuelTime(stack));
	}
}
