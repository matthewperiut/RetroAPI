package net.minecraft.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class CraftingRecipeManager {
	private static final CraftingRecipeManager INSTANCE = new CraftingRecipeManager();
	private List<CraftingRecipe> recipes = new ArrayList<>();

	public static final CraftingRecipeManager getInstance() {
		return INSTANCE;
	}

	private CraftingRecipeManager() {
		new ToolRecipes().add(this);
		new WeaponRecipes().add(this);
		new StorageBlockRecipes().add(this);
		new FoodRecipes().add(this);
		new BasicBlockRecipes().add(this);
		new ArmorRecipes().add(this);
		new DyeRecipes().add(this);
		this.addShapedRecipe(new ItemStack(Item.PAPER, 3), "###", '#', Item.SUGAR_CANE);
		this.addShapedRecipe(new ItemStack(Item.BOOK, 1), "#", "#", "#", '#', Item.PAPER);
		this.addShapedRecipe(new ItemStack(Block.FENCE, 2), "###", "###", '#', Item.STICK);
		this.addShapedRecipe(new ItemStack(Block.JUKEBOX, 1), "###", "#X#", "###", '#', Block.PLANKS, 'X', Item.DIAMOND);
		this.addShapedRecipe(new ItemStack(Block.NOTE_BLOCK, 1), "###", "#X#", "###", '#', Block.PLANKS, 'X', Item.REDSTONE);
		this.addShapedRecipe(new ItemStack(Block.BOOKSHELF, 1), "###", "XXX", "###", '#', Block.PLANKS, 'X', Item.BOOK);
		this.addShapedRecipe(new ItemStack(Block.SNOW_BLOCK, 1), "##", "##", '#', Item.SNOWBALL);
		this.addShapedRecipe(new ItemStack(Block.CLAY, 1), "##", "##", '#', Item.CLAY);
		this.addShapedRecipe(new ItemStack(Block.BRICKS, 1), "##", "##", '#', Item.BRICK);
		this.addShapedRecipe(new ItemStack(Block.GLOWSTONE, 1), "##", "##", '#', Item.GLOWSTONE_DUST);
		this.addShapedRecipe(new ItemStack(Block.WOOL, 1), "##", "##", '#', Item.STRING);
		this.addShapedRecipe(new ItemStack(Block.TNT, 1), "X#X", "#X#", "X#X", 'X', Item.GUNPOWDER, '#', Block.SAND);
		this.addShapedRecipe(new ItemStack(Block.SLAB, 3, 3), "###", '#', Block.COBBLESTONE);
		this.addShapedRecipe(new ItemStack(Block.SLAB, 3, 0), "###", '#', Block.STONE);
		this.addShapedRecipe(new ItemStack(Block.SLAB, 3, 1), "###", '#', Block.SANDSTONE);
		this.addShapedRecipe(new ItemStack(Block.SLAB, 3, 2), "###", '#', Block.PLANKS);
		this.addShapedRecipe(new ItemStack(Block.LADDER, 2), "# #", "###", "# #", '#', Item.STICK);
		this.addShapedRecipe(new ItemStack(Item.WOODEN_DOOR, 1), "##", "##", "##", '#', Block.PLANKS);
		this.addShapedRecipe(new ItemStack(Block.TRAPDOOR, 2), "###", "###", '#', Block.PLANKS);
		this.addShapedRecipe(new ItemStack(Item.IRON_DOOR, 1), "##", "##", "##", '#', Item.IRON_INGOT);
		this.addShapedRecipe(new ItemStack(Item.SIGN, 1), "###", "###", " X ", '#', Block.PLANKS, 'X', Item.STICK);
		this.addShapedRecipe(new ItemStack(Item.CAKE, 1), "AAA", "BEB", "CCC", 'A', Item.MILK_BUCKET, 'B', Item.SUGAR, 'C', Item.WHEAT, 'E', Item.EGG);
		this.addShapedRecipe(new ItemStack(Item.SUGAR, 1), "#", '#', Item.SUGAR_CANE);
		this.addShapedRecipe(new ItemStack(Block.PLANKS, 4), "#", '#', Block.LOG);
		this.addShapedRecipe(new ItemStack(Item.STICK, 4), "#", "#", '#', Block.PLANKS);
		this.addShapedRecipe(new ItemStack(Block.TORCH, 4), "X", "#", 'X', Item.COAL, '#', Item.STICK);
		this.addShapedRecipe(new ItemStack(Block.TORCH, 4), "X", "#", 'X', new ItemStack(Item.COAL, 1, 1), '#', Item.STICK);
		this.addShapedRecipe(new ItemStack(Item.BOWL, 4), "# #", " # ", '#', Block.PLANKS);
		this.addShapedRecipe(new ItemStack(Block.RAIL, 16), "X X", "X#X", "X X", 'X', Item.IRON_INGOT, '#', Item.STICK);
		this.addShapedRecipe(new ItemStack(Block.POWERED_RAIL, 6), "X X", "X#X", "XRX", 'X', Item.GOLD_INGOT, 'R', Item.REDSTONE, '#', Item.STICK);
		this.addShapedRecipe(new ItemStack(Block.DETECTOR_RAIL, 6), "X X", "X#X", "XRX", 'X', Item.IRON_INGOT, 'R', Item.REDSTONE, '#', Block.STONE_PRESSURE_PLATE);
		this.addShapedRecipe(new ItemStack(Item.MINECART, 1), "# #", "###", '#', Item.IRON_INGOT);
		this.addShapedRecipe(new ItemStack(Block.JACK_O_LANTERN, 1), "A", "B", 'A', Block.PUMPKIN, 'B', Block.TORCH);
		this.addShapedRecipe(new ItemStack(Item.CHEST_MINECART, 1), "A", "B", 'A', Block.CHEST, 'B', Item.MINECART);
		this.addShapedRecipe(new ItemStack(Item.FURNACE_MINECART, 1), "A", "B", 'A', Block.FURNACE, 'B', Item.MINECART);
		this.addShapedRecipe(new ItemStack(Item.BOAT, 1), "# #", "###", '#', Block.PLANKS);
		this.addShapedRecipe(new ItemStack(Item.BUCKET, 1), "# #", " # ", '#', Item.IRON_INGOT);
		this.addShapedRecipe(new ItemStack(Item.FLINT_AND_STEEL, 1), "A ", " B", 'A', Item.IRON_INGOT, 'B', Item.FLINT);
		this.addShapedRecipe(new ItemStack(Item.BREAD, 1), "###", '#', Item.WHEAT);
		this.addShapedRecipe(new ItemStack(Block.WOODEN_STAIRS, 4), "#  ", "## ", "###", '#', Block.PLANKS);
		this.addShapedRecipe(new ItemStack(Item.FISHING_ROD, 1), "  #", " #X", "# X", '#', Item.STICK, 'X', Item.STRING);
		this.addShapedRecipe(new ItemStack(Block.COBBLESTONE_STAIRS, 4), "#  ", "## ", "###", '#', Block.COBBLESTONE);
		this.addShapedRecipe(new ItemStack(Item.PAINTING, 1), "###", "#X#", "###", '#', Item.STICK, 'X', Block.WOOL);
		this.addShapedRecipe(new ItemStack(Item.GOLDEN_APPLE, 1), "###", "#X#", "###", '#', Block.GOLD_BLOCK, 'X', Item.APPLE);
		this.addShapedRecipe(new ItemStack(Block.LEVER, 1), "X", "#", '#', Block.COBBLESTONE, 'X', Item.STICK);
		this.addShapedRecipe(new ItemStack(Block.LIT_REDSTONE_TORCH, 1), "X", "#", '#', Item.STICK, 'X', Item.REDSTONE);
		this.addShapedRecipe(new ItemStack(Item.REPEATER, 1), "#X#", "III", '#', Block.LIT_REDSTONE_TORCH, 'X', Item.REDSTONE, 'I', Block.STONE);
		this.addShapedRecipe(new ItemStack(Item.CLOCK, 1), " # ", "#X#", " # ", '#', Item.GOLD_INGOT, 'X', Item.REDSTONE);
		this.addShapedRecipe(new ItemStack(Item.COMPASS, 1), " # ", "#X#", " # ", '#', Item.IRON_INGOT, 'X', Item.REDSTONE);
		this.addShapedRecipe(new ItemStack(Item.MAP, 1), "###", "#X#", "###", '#', Item.PAPER, 'X', Item.COMPASS);
		this.addShapedRecipe(new ItemStack(Block.BUTTON, 1), "#", "#", '#', Block.STONE);
		this.addShapedRecipe(new ItemStack(Block.STONE_PRESSURE_PLATE, 1), "##", '#', Block.STONE);
		this.addShapedRecipe(new ItemStack(Block.WOODEN_PRESSURE_PLATE, 1), "##", '#', Block.PLANKS);
		this.addShapedRecipe(new ItemStack(Block.DISPENSER, 1), "###", "#X#", "#R#", '#', Block.COBBLESTONE, 'X', Item.BOW, 'R', Item.REDSTONE);
		this.addShapedRecipe(new ItemStack(Block.PISTON, 1), "TTT", "#X#", "#R#", '#', Block.COBBLESTONE, 'X', Item.IRON_INGOT, 'R', Item.REDSTONE, 'T', Block.PLANKS);
		this.addShapedRecipe(new ItemStack(Block.STICKY_PISTON, 1), "S", "P", 'S', Item.SLIMEBALL, 'P', Block.PISTON);
		this.addShapedRecipe(new ItemStack(Item.BED, 1), "###", "XXX", '#', Block.WOOL, 'X', Block.PLANKS);
		Collections.sort(this.recipes, new Comparator<CraftingRecipe>() {
			public int compare(CraftingRecipe craftingRecipe, CraftingRecipe craftingRecipe2) {
				if (craftingRecipe instanceof ShapelessRecipe && craftingRecipe2 instanceof ShapedRecipe) {
					return 1;
				} else if (craftingRecipe2 instanceof ShapelessRecipe && craftingRecipe instanceof ShapedRecipe) {
					return -1;
				} else if (craftingRecipe2.getSize() < craftingRecipe.getSize()) {
					return -1;
				} else {
					return craftingRecipe2.getSize() > craftingRecipe.getSize() ? 1 : 0;
				}
			}
		});
		System.out.println(this.recipes.size() + " recipes");
	}

	void addShapedRecipe(ItemStack output, Object... input) {
		String string3 = "";
		int i = 0;
		int j = 0;
		int k = 0;
		if (input[i] instanceof String[]) {
			String[] strings = (String[])input[i++];

			for (int l = 0; l < strings.length; l++) {
				String string13 = strings[l];
				k++;
				j = string13.length();
				string3 = string3 + string13;
			}
		} else {
			while (input[i] instanceof String) {
				String string8 = (String)input[i++];
				k++;
				j = string8.length();
				string3 = string3 + string8;
			}
		}

		HashMap hashMap = new HashMap();

		while (i < input.length) {
			Character character = (Character)input[i];
			Object object14 = null;
			if (input[i + 1] instanceof Item) {
				object14 = new ItemStack((Item)input[i + 1]);
			} else if (input[i + 1] instanceof Block) {
				object14 = new ItemStack((Block)input[i + 1], 1, -1);
			} else if (input[i + 1] instanceof ItemStack) {
				object14 = (ItemStack)input[i + 1];
			}

			hashMap.put(character, object14);
			i += 2;
		}

		ItemStack[] itemStacks = new ItemStack[j * k];

		for (int m = 0; m < j * k; m++) {
			int n = string3.charAt(m);
			if (hashMap.containsKey(Character.valueOf((char)n))) {
				itemStacks[m] = ((ItemStack)hashMap.get(Character.valueOf((char)n))).copy();
			} else {
				itemStacks[m] = null;
			}
		}

		this.recipes.add(new ShapedRecipe(j, k, itemStacks, output));
	}

	void addShapelessRecipe(ItemStack output, Object... input) {
		ArrayList arrayList = new ArrayList();

		for (Object object : input) {
			if (object instanceof ItemStack) {
				arrayList.add(((ItemStack)object).copy());
			} else if (object instanceof Item) {
				arrayList.add(new ItemStack((Item)object));
			} else {
				if (!(object instanceof Block)) {
					throw new RuntimeException("Invalid shapeless recipy!");
				}

				arrayList.add(new ItemStack((Block)object));
			}
		}

		this.recipes.add(new ShapelessRecipe(output, arrayList));
	}

	public ItemStack craft(CraftingInventory craftingInventory) {
		for (int i = 0; i < this.recipes.size(); i++) {
			CraftingRecipe craftingRecipe = this.recipes.get(i);
			if (craftingRecipe.matches(craftingInventory)) {
				return craftingRecipe.craft(craftingInventory);
			}
		}

		return null;
	}

	public List<CraftingRecipe> getRecipes() {
		return this.recipes;
	}
}
