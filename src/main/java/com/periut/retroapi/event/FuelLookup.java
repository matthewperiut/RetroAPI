package com.periut.retroapi.event;

import net.minecraft.item.ItemStack;

/**
 * Dynamic furnace fuel (replaces Forge's {@code registerFuelHandler}). Consulted by
 * {@link com.periut.retroapi.register.recipe.RetroRecipes#getFuelTime(ItemStack)} for stacks with no
 * static {@code addFuel} entry. Return 0 for "not mine"; the first positive answer wins.
 */
@FunctionalInterface
public interface FuelLookup {
	Event<FuelLookup> EVENT = EventFactory.createArrayBacked(FuelLookup.class, listeners -> stack -> {
		for (FuelLookup listener : listeners) {
			int time = listener.getFuelTime(stack);
			if (time > 0) {
				return time;
			}
		}
		return 0;
	});

	/** @return burn time in ticks, or 0 if this listener has no answer for {@code stack} */
	int getFuelTime(ItemStack stack);
}
