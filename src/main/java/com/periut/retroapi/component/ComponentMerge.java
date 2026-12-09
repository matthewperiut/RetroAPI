package com.periut.retroapi.component;

import java.util.Map;

import net.minecraft.item.ItemStack;

/**
 * Beta merges stacks by id and damage only. Two stacks whose RetroAPI components differ must not
 * merge, or the merged-in stack's components are silently lost (picking up a picked-shape block,
 * a charged/named item, ...). Used by the inventory and screen-handler merge hooks.
 */
public final class ComponentMerge {
	private ComponentMerge() {
	}

	public static boolean sameComponents(ItemStack a, ItemStack b) {
		if (a == null || b == null || a == b) {
			return true;
		}
		Map<RetroComponentType<?>, Object> ca = ((RetroComponentHolder) (Object) a).retroapi$components();
		Map<RetroComponentType<?>, Object> cb = ((RetroComponentHolder) (Object) b).retroapi$components();
		// Kept components of a missing mod: only a copy of the same stack (same compound) may merge, so
		// merging can never drop them. Conservative: equal-content compounds read separately stay apart.
		if (((RetroComponentHolder) (Object) a).retroapi$unknownComponents()
				!= ((RetroComponentHolder) (Object) b).retroapi$unknownComponents()) {
			return false;
		}
		return ca.equals(cb);
	}
}
