package paulevs.bhcreative.api;

import com.periut.retroapi.register.item.ObtainableItems;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.modificationstation.stationapi.api.block.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * BHCreative's block-to-picked-item table. Provided by RetroAPI.
 *
 * <p>The default answer is RetroAPI's own pick table ({@link ObtainableItems#pickedItemId}), so a lit
 * furnace converts to a furnace and a door block to its item, as BHCreative's built-in converters did.
 * Converters registered here answer {@link #convert}; RetroAPI's middle-click picker keeps its own table.
 */
public class BlockSelectAPI {
	private static final Map<Block, BiFunction<BlockState, Integer, ItemStack>> CONVERTERS = new HashMap<>();
	private static final BiFunction<BlockState, Integer, ItemStack> DEFAULT = (state, meta) -> {
		final int id = ObtainableItems.pickedItemId(state.getBlock().id);
		if (id <= 0 || id >= Item.ITEMS.length || Item.ITEMS[id] == null) {
			return null;
		}
		return new ItemStack(id, 1, Item.ITEMS[id].hasSubtypes() ? meta : 0);
	};

	public static void registerConverter(Block block, BiFunction<BlockState, Integer, ItemStack> converter) {
		CONVERTERS.put(block, converter);
	}

	public static void registerConverter(Block block, Function<BlockState, ItemStack> converter) {
		CONVERTERS.put(block, (state, meta) -> converter.apply(state));
	}

	public static void registerConverter(Block block, Item item) {
		registerConverter(block, (Function<BlockState, ItemStack>) state -> new ItemStack(item));
	}

	public static void registerConverter(Block block, Block target) {
		registerConverter(block, (Function<BlockState, ItemStack>) state -> new ItemStack(target));
	}

	/** Whether a mod registered a converter for this block (else {@link #convert} is RetroAPI's table). */
	public static boolean hasConverter(Block block) {
		return CONVERTERS.containsKey(block);
	}

	public static ItemStack convert(BlockState state, int meta) {
		return CONVERTERS.getOrDefault(state.getBlock(), DEFAULT).apply(state, meta);
	}
}
