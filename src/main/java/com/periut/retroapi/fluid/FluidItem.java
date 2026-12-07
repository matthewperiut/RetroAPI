package com.periut.retroapi.fluid;

import net.minecraft.item.ItemStack;

/**
 * An item that carries fluid: a bucket, a cell, a can. Implement it on your {@code Item} subclass, or
 * register an adapter for an item you do not own with {@link FluidItems#register}; look either up with
 * {@link FluidItems#find}. This replaces Forge's {@code registerCustomBucketHandler}.
 *
 * <p>The defaults store variant + amount on the stack in the {@code retroapi:fluid} component (beta
 * ItemStacks have no nbt tag of their own; RetroAPI's components persist and sync it). Only the capacity
 * must be supplied. Values describe the whole stack, so fluid items are expected to have a max count of 1.
 */
public interface FluidItem {

	/** How much this stack can hold, in millibuckets. */
	long getFluidCapacity(ItemStack stack);

	/** The fluid in this stack, or {@link FluidVariant#BLANK}. */
	default FluidVariant getFluid(ItemStack stack) {
		return FluidItems.readVariant(stack);
	}

	default long getFluidAmount(ItemStack stack) {
		return FluidItems.readAmount(stack);
	}

	/**
	 * Sets the stack's contents in place. A blank variant or an amount of 0 empties it.
	 *
	 * @return false (stack unchanged) if this item cannot hold that variant/amount
	 */
	default boolean setFluid(ItemStack stack, FluidVariant variant, long amount) {
		if (amount < 0 || amount > getFluidCapacity(stack)) {
			return false;
		}
		FluidItems.write(stack, variant, amount);
		return true;
	}
}
