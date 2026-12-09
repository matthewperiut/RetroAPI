package com.periut.retroapi.fluid;

import com.periut.retroapi.component.RetroComponentType;
import com.periut.retroapi.component.RetroComponents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

import com.periut.retroapi.registry.ContentKeyedMap;

/**
 * Stack -> {@link FluidItem} lookup (the bucket-handler registry) and the {@code retroapi:fluid}
 * component behind {@link FluidItem}'s defaults. The vanilla empty/water/lava buckets are registered as
 * built-ins: filling one switches the stack's item id, exactly as vanilla does.
 */
public final class FluidItems {

	/** {@code fluid}, optional {@code meta}, {@code amount}. Absent on an empty stack. */
	public static final RetroComponentType<NbtCompound> COMPONENT = RetroComponents.registerSupplied(
		NamespacedIdentifiers.from("retroapi", "fluid"), NbtCompound::new, RetroComponentType.NBT);

	// Keyed by the Item behind the id, so a handler follows its item when a world remaps it.
	private static final ContentKeyedMap<FluidItem> ADAPTERS = ContentKeyedMap.items();
	private static boolean bootstrapped;

	private FluidItems() {
	}

	/** Registers a handler for an item that does not implement {@link FluidItem} itself. Call from initRetro(). */
	public static synchronized void register(int itemId, FluidItem handler) {
		if (ADAPTERS.putIfAbsent(itemId, handler) != null) {
			throw new IllegalStateException("Item " + itemId + " already has a FluidItem handler");
		}
	}

	/** The fluid handler for this stack, or null if it carries no fluid. */
	public static FluidItem find(ItemStack stack) {
		if (stack == null) {
			return null;
		}
		Item item = stack.getItem();
		if (item instanceof FluidItem fluidItem) {
			return fluidItem;
		}
		return ADAPTERS.get(stack.itemId);
	}

	static FluidVariant readVariant(ItemStack stack) {
		return RetroComponents.has(stack, COMPONENT)
			? FluidVariant.fromNbt(RetroComponents.get(stack, COMPONENT)) : FluidVariant.BLANK;
	}

	static long readAmount(ItemStack stack) {
		return RetroComponents.has(stack, COMPONENT) ? RetroComponents.get(stack, COMPONENT).getLong("amount") : 0;
	}

	static void write(ItemStack stack, FluidVariant variant, long amount) {
		if (variant.isBlank() || amount <= 0) {
			RetroComponents.remove(stack, COMPONENT);
			return;
		}
		NbtCompound nbt = new NbtCompound();
		variant.writeNbt(nbt);
		nbt.putLong("amount", amount);
		RetroComponents.set(stack, COMPONENT, nbt);
	}

	/**
	 * Called once from RetroAPI's init: registers the component before any save is read (an unregistered
	 * component is dropped on load) and the vanilla bucket handlers.
	 */
	public static synchronized void bootstrap() {
		if (bootstrapped) {
			return;
		}
		bootstrapped = true;
		FluidItem bucket = new VanillaBucket();
		register(Item.BUCKET.id, bucket);
		register(Item.WATER_BUCKET.id, bucket);
		register(Item.LAVA_BUCKET.id, bucket);
	}

	/** Empty / water / lava bucket: holds exactly one bucket of water or lava, stored as the item id. */
	private static final class VanillaBucket implements FluidItem {
		@Override
		public long getFluidCapacity(ItemStack stack) {
			return RetroFluid.BUCKET;
		}

		@Override
		public FluidVariant getFluid(ItemStack stack) {
			if (stack.itemId == Item.WATER_BUCKET.id) {
				return RetroFluid.WATER.variant();
			}
			if (stack.itemId == Item.LAVA_BUCKET.id) {
				return RetroFluid.LAVA.variant();
			}
			return FluidVariant.BLANK;
		}

		@Override
		public long getFluidAmount(ItemStack stack) {
			return getFluid(stack).isBlank() ? 0 : RetroFluid.BUCKET;
		}

		@Override
		public boolean setFluid(ItemStack stack, FluidVariant variant, long amount) {
			if (variant.isBlank() || amount == 0) {
				stack.itemId = Item.BUCKET.id;
				return true;
			}
			if (amount != RetroFluid.BUCKET) {
				return false;
			}
			if (variant.equals(RetroFluid.WATER.variant())) {
				stack.itemId = Item.WATER_BUCKET.id;
			} else if (variant.equals(RetroFluid.LAVA.variant())) {
				stack.itemId = Item.LAVA_BUCKET.id;
			} else {
				return false;
			}
			return true;
		}
	}
}
