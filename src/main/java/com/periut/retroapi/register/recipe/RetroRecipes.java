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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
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
			trackAdded(() -> StationBridges.get().addShapedRecipe(output, recipe));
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

		addTracked(new RetroShapedRecipe(width, height, ingredients, output));
	}

	/**
	 * Adds a shapeless crafting recipe.
	 *
	 * @param output      the result item stack
	 * @param ingredients the ingredients ({@link ItemStack} exact, or {@link Item}/{@link Block} wildcard)
	 */
	public static void addShapeless(ItemStack output, Object... ingredients) {
		if (hasStationAPI()) {
			trackAdded(() -> StationBridges.get().addShapelessRecipe(output, ingredients));
			return;
		}

		ItemStack[] stacks = new ItemStack[ingredients.length];
		for (int i = 0; i < ingredients.length; i++) {
			stacks[i] = resolveIngredient(ingredients[i]);
		}

		addTracked(new RetroShapelessRecipe(output, stacks));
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
		// appended recipes keep their order (the sort is stable)
		return recipeRank(a) == 3 ? 0 : Integer.compare(b.getSize(), a.getSize());
	};

	/**
	 * For a recipe added to vanilla's list after vanilla sorted it (ModLoader and Forge mods): every later sort
	 * leaves it behind the others, in the order added, so it cannot start winning over a vanilla recipe.
	 */
	public static void keepAppended(CraftingRecipe recipe) {
		APPENDED.add(recipe);
	}

	private static final Set<CraftingRecipe> APPENDED = Collections.newSetFromMap(new IdentityHashMap<>());

	private static int recipeRank(CraftingRecipe r) {
		if (APPENDED.contains(r)) return 3;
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

	// ---------------------------------------------------------------- removal / replacement

	/** Removal rules, in registration order. They persist: see {@link #applyRemovals()}. */
	private static final List<Predicate<CraftingRecipe>> REMOVALS = new ArrayList<>();

	/**
	 * Recipes added through this class, mapped to how many removal rules existed when each was added.
	 * A rule never removes a recipe added after it, so {@code remove(x)} followed by {@code addShaped(x, ...)}
	 * keeps the new recipe even when the rules are re-applied.
	 */
	private static final Map<CraftingRecipe, Integer> ADDED_AT = new IdentityHashMap<>();

	private static void addTracked(CraftingRecipe recipe) {
		ADDED_AT.put(recipe, REMOVALS.size());
		getCraftingRecipes().add(recipe);
	}

	/** StationAPI path: the bridge builds the recipe, so find it by what appeared in the list. */
	private static void trackAdded(Runnable add) {
		List<CraftingRecipe> recipes = getCraftingRecipes();
		Set<CraftingRecipe> before = Collections.newSetFromMap(new IdentityHashMap<>());
		before.addAll(recipes);
		add.run();
		for (CraftingRecipe recipe : recipes) {
			if (!before.contains(recipe)) ADDED_AT.put(recipe, REMOVALS.size());
		}
	}

	/**
	 * Matches recipes whose output is the given stack's item, and its metadata unless the stack's damage is
	 * {@code -1} (any metadata). Compares {@link Item} objects, so it survives id remapping.
	 */
	public static Predicate<CraftingRecipe> outputMatches(ItemStack output) {
		Item item = output.getItem();
		int damage = output.getDamage();
		return recipe -> {
			ItemStack result = recipe.getOutput();
			return result != null && result.getItem() == item && (damage == -1 || result.getDamage() == damage);
		};
	}

	/**
	 * Removes every crafting recipe (vanilla shaped/shapeless, RetroAPI's, other mods') matching the filter,
	 * and keeps it removed: the rule is remembered and re-applied whenever something rebuilds the recipe list
	 * (RetroTweaks' recipe tweaks restore vanilla's recipes on every config save). Recipes added through
	 * {@link #addShaped}/{@link #addShapeless} after this call are never affected by it. Call from
	 * {@code initRetro()} on both sides. Returns how many recipes were removed now.
	 */
	public static int removeIf(Predicate<CraftingRecipe> filter) {
		REMOVALS.add(filter);
		return applyRemoval(REMOVALS.size() - 1);
	}

	/** {@link #removeIf} for every recipe producing {@code output}'s item (and metadata; damage -1 = any). */
	public static int remove(ItemStack output) {
		return removeIf(outputMatches(output));
	}

	/**
	 * Replaces every recipe producing {@code output}'s item (and metadata) with one new shaped recipe
	 * (same arguments as {@link #addShaped}).
	 */
	public static void replace(ItemStack output, Object... shapedRecipe) {
		remove(output);
		addShaped(output, shapedRecipe);
	}

	/** Same as {@link #remove(ItemStack)}; kept for existing callers. */
	public static int removeRecipe(ItemStack output) {
		return remove(output);
	}

	/**
	 * Re-applies every removal rule. Called by anything that rebuilds the crafting list from scratch;
	 * a no-op when no rule was registered. Returns how many recipes were removed.
	 */
	public static int applyRemovals() {
		// Also called from the recipe manager's constructor (RetroTweaks), before getInstance() is set.
		if (REMOVALS.isEmpty()) return 0;
		int removed = 0;
		for (int i = 0; i < REMOVALS.size(); i++) removed += applyRemoval(i);
		return removed;
	}

	private static int applyRemoval(int index) {
		Predicate<CraftingRecipe> filter = REMOVALS.get(index);
		List<CraftingRecipe> recipes = getCraftingRecipes();
		int before = recipes.size();
		recipes.removeIf(recipe -> {
			Integer addedAt = ADDED_AT.get(recipe);
			return (addedAt == null || addedAt <= index) && filter.test(recipe);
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

	/** Metadata-specific smelting: input id -> (input metadata -> output). Checked before the id-only table. */
	private static final Map<Integer, Map<Integer, ItemStack>> META_SMELTING = new HashMap<>();

	/**
	 * Adds a smelting recipe for one metadata of an input (Forge's {@code FurnaceRecipes.addSmelting(id, meta,
	 * out)}). It wins over an id-only recipe for the same id; other metadata still use the id-only one.
	 * The vanilla furnace honours it through {@code FurnaceMetaSmeltingMixin}; a modded machine should call
	 * {@link #getSmeltingResult(ItemStack)}. Under StationAPI it is handed to StationAPI's stack smelting.
	 */
	public static void addSmelting(int inputId, int inputMeta, ItemStack output) {
		if (hasStationAPI()) {
			StationBridges.get().addMetaSmeltingRecipe(new ItemStack(inputId, 1, inputMeta), output);
			return;
		}
		META_SMELTING.computeIfAbsent(inputId, k -> new HashMap<>()).put(inputMeta, output);
	}

	/**
	 * What {@code input} smelts into: a metadata-specific recipe first, then the furnace's id-only table
	 * (vanilla and {@link #addSmelting(int, ItemStack)}), or null. Like vanilla's {@code craft}, the returned
	 * stack is the registered one: copy it before changing it. Machines with a smelting slot should use this
	 * instead of {@code SmeltingRecipeManager.craft(id)}.
	 */
	public static ItemStack getSmeltingResult(ItemStack input) {
		if (input == null) return null;
		if (hasStationAPI()) {
			ItemStack result = StationBridges.get().smeltingResult(input);
			if (result != null) return result;
		}
		ItemStack meta = getMetaSmeltingResult(input.itemId, input.getDamage());
		return meta != null ? meta : SmeltingRecipeManager.getInstance().craft(input.itemId);
	}

	/** The metadata-specific recipe for this id and metadata only, or null. */
	public static ItemStack getMetaSmeltingResult(int inputId, int inputMeta) {
		Map<Integer, ItemStack> byMeta = META_SMELTING.get(inputId);
		return byMeta == null ? null : byMeta.get(inputMeta);
	}

	/** Read-only view of the metadata-specific smelting recipes (input id -> metadata -> output), for recipe viewers. */
	public static Map<Integer, Map<Integer, ItemStack>> getMetaSmeltingRecipes() {
		return Collections.unmodifiableMap(META_SMELTING);
	}

	/** Repoints metadata smelting at post-remap ids. Called by {@link IdRemap#apply()}. */
	public static void remapMetaSmelting(IdRemap remap) {
		if (META_SMELTING.isEmpty()) return;
		Map<Integer, Map<Integer, ItemStack>> rebuilt = new HashMap<>();
		for (Map.Entry<Integer, Map<Integer, ItemStack>> entry : META_SMELTING.entrySet()) {
			for (ItemStack output : entry.getValue().values()) remap.fix(output);
			rebuilt.put(remap.map(entry.getKey()), entry.getValue());
		}
		META_SMELTING.clear();
		META_SMELTING.putAll(rebuilt);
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
