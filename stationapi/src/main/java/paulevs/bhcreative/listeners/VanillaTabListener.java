package paulevs.bhcreative.listeners;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.modificationstation.stationapi.api.util.Identifier;
import paulevs.bhcreative.api.SimpleTab;
import paulevs.bhcreative.registry.TabRegistryEvent;

/**
 * BHCreative's vanilla tabs, which some mods add to directly (e.g. {@code tabOtherBlocks.addItem}).
 *
 * <p>RetroAPI already has vanilla tabs, so these are not tabs of their own: whatever a mod adds to one is
 * appended to the matching RetroAPI vanilla tab (see {@code BHCreativeCompat}). Not an entrypoint.
 */
public class VanillaTabListener {
	public static SimpleTab tabFullBlocks = tab("full_blocks", new ItemStack(Block.BRICKS));
	public static SimpleTab tabOtherBlocks = tab("other_blocks", new ItemStack(Block.CRAFTING_TABLE));
	public static SimpleTab tabTools = tab("tools", new ItemStack(Item.IRON_PICKAXE));
	public static SimpleTab tabWeapons = tab("weapons", new ItemStack(Item.IRON_SWORD));
	public static SimpleTab tabResources = tab("resources", new ItemStack(Item.DIAMOND));
	public static SimpleTab tabFood = tab("food", new ItemStack(Item.BREAD));
	public static SimpleTab tabItems = tab("other_items", new ItemStack(Item.BUCKET));

	private static SimpleTab tab(String path, ItemStack icon) {
		return new SimpleTab(Identifier.of("bhcreative:" + path), icon);
	}

	/** BHCreative filled its vanilla tabs here; RetroAPI's own vanilla tabs already hold that content. */
	public void registerVanillaTabs(TabRegistryEvent event) {
	}
}
