package com.periut.retroapi.inventory.sided;

import com.periut.retroapi.component.RetroComponentHolder;
import com.periut.retroapi.util.RetroDirection;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.periut.retroapi.registry.ContentKeyedMap;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Finds the inventory on a block face and moves items through it while honouring {@link SidedInventory} rules.
 * Shaped like {@code FluidLookup} / {@code EnergyLookup}: register providers from {@code initRetro()} only.
 *
 * <p>Most blocks need no registration: {@link #find} falls back to the block entity when it is an
 * {@link Inventory}. The vanilla furnace is exposed with Forge's faces (top: input, bottom: fuel,
 * sides: output). Register a provider only to expose something other than the block entity itself
 * (a double chest, a multiblock's controller, ...).
 *
 * <pre>{@code
 * Inventory target = SidedInventories.find(world, x + 1, y, z, RetroDirection.WEST);
 * int moved = SidedInventories.insert(target, stack, RetroDirection.WEST, false);
 * stack.count -= moved;
 * }</pre>
 *
 * <p>{@code side} is always the face of the target block being accessed; {@code null} means no particular side
 * (the whole inventory, and {@link SidedInventory} implementations receive {@code null}).
 */
public final class SidedInventories {

	@FunctionalInterface
	public interface Provider {
		/** The inventory exposed on {@code side}, or null if none. */
		Inventory find(World world, int x, int y, int z, RetroDirection side);
	}

	// Keyed by the Block behind the id, so a provider follows its block when a world remaps it.
	private static final ContentKeyedMap<Provider> PROVIDERS = ContentKeyedMap.blocks();

	private SidedInventories() {
	}

	/** Registers the provider for a block id. Throws if that block already has one. */
	public static synchronized void register(int blockId, Provider provider) {
		if (PROVIDERS.putIfAbsent(blockId, provider) != null) {
			throw new IllegalStateException("Block " + blockId + " already has a SidedInventories provider");
		}
	}

	/** The inventory at a position seen from {@code side}, or null. May or may not be a {@link SidedInventory}. */
	public static Inventory find(World world, int x, int y, int z, RetroDirection side) {
		Provider provider = PROVIDERS.get(world.getBlockId(x, y, z));
		if (provider != null) {
			return provider.find(world, x, y, z, side);
		}
		BlockEntity blockEntity = world.getBlockEntity(x, y, z);
		return blockEntity instanceof Inventory inventory ? VanillaSidedInventories.wrap(inventory) : null;
	}

	/** First slot reachable from {@code side}: the sided start, or 0 for a plain inventory. */
	public static int startSlot(Inventory inventory, RetroDirection side) {
		return inventory instanceof SidedInventory sided ? sided.getSideStartSlot(side) : 0;
	}

	/** Slots reachable from {@code side}, clamped to the inventory; 0 if the side has none. */
	public static int slotCount(Inventory inventory, RetroDirection side) {
		int start = startSlot(inventory, side);
		int count = inventory instanceof SidedInventory sided ? sided.getSideSlotCount(side) : inventory.size();
		if (start < 0 || count <= 0 || start >= inventory.size()) return 0;
		return Math.min(count, inventory.size() - start);
	}

	public static boolean canInsert(Inventory inventory, int slot, ItemStack stack, RetroDirection side) {
		return !(inventory instanceof SidedInventory sided) || sided.canInsertItem(slot, stack, side);
	}

	public static boolean canExtract(Inventory inventory, int slot, ItemStack stack, RetroDirection side) {
		return !(inventory instanceof SidedInventory sided) || sided.canExtractItem(slot, stack, side);
	}

	/**
	 * Puts as much of {@code stack} as fits into the slots {@code side} reaches: first onto matching stacks,
	 * then into empty slots. {@code stack} itself is never modified; subtract the returned count yourself.
	 *
	 * @return the number of items moved (or that would move, when {@code simulate})
	 */
	public static int insert(Inventory inventory, ItemStack stack, RetroDirection side, boolean simulate) {
		if (inventory == null || stack == null || stack.count <= 0) return 0;
		int start = startSlot(inventory, side);
		int end = start + slotCount(inventory, side);
		int limit = Math.min(inventory.getMaxCountPerStack(), stack.getMaxCount());
		int remaining = stack.count;

		for (int pass = 0; pass < 2 && remaining > 0; pass++) {
			for (int slot = start; slot < end && remaining > 0; slot++) {
				ItemStack inSlot = inventory.getStack(slot);
				boolean merging = pass == 0;
				if (merging ? inSlot == null || !canStack(inSlot, stack) : inSlot != null) continue;
				if (!canInsert(inventory, slot, stack, side)) continue;
				int has = merging ? inSlot.count : 0;
				int move = Math.min(remaining, limit - has);
				if (move <= 0) continue;
				if (!simulate) {
					if (merging) {
						inSlot.count += move;
					} else {
						ItemStack placed = stack.copy();
						placed.count = move;
						inventory.setStack(slot, placed);
					}
				}
				remaining -= move;
			}
		}

		int moved = stack.count - remaining;
		if (moved > 0 && !simulate) inventory.markDirty();
		return moved;
	}

	/**
	 * Takes up to {@code maxCount} items of one kind out of the slots {@code side} reaches: the first slot whose
	 * stack passes {@code filter} (null: any) and the side's extract rule picks the kind, further matching slots
	 * top it up.
	 *
	 * @return the items taken (or that would be taken, when {@code simulate}); its {@code count} is the moved
	 *         count. Null if nothing could be taken.
	 */
	public static ItemStack extract(Inventory inventory, RetroDirection side, int maxCount,
			Predicate<ItemStack> filter, boolean simulate) {
		if (inventory == null || maxCount <= 0) return null;
		int start = startSlot(inventory, side);
		int end = start + slotCount(inventory, side);
		ItemStack result = null;

		for (int slot = start; slot < end; slot++) {
			ItemStack inSlot = inventory.getStack(slot);
			if (inSlot == null || inSlot.count <= 0) continue;
			if (result == null ? filter != null && !filter.test(inSlot) : !canStack(inSlot, result)) continue;
			if (!canExtract(inventory, slot, inSlot, side)) continue;
			int want = maxCount - (result == null ? 0 : result.count);
			int take = Math.min(want, inSlot.count);
			if (result == null) {
				result = inSlot.copy();
				result.count = 0;
			}
			if (!simulate) inventory.removeStack(slot, take);
			result.count += take;
			if (result.count >= maxCount) break;
		}
		return result;
	}

	/** Same item, damage and RetroAPI components: safe to merge without losing data. */
	static boolean canStack(ItemStack a, ItemStack b) {
		if (!a.isItemEqual(b)) return false;
		if ((Object) a instanceof RetroComponentHolder ha && (Object) b instanceof RetroComponentHolder hb) {
			return Objects.equals(ha.retroapi$components(), hb.retroapi$components());
		}
		return true;
	}
}
