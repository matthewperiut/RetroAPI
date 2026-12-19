package com.periut.retroapi.component;

import java.util.Map;
import java.util.Objects;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;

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
		return sameValues((RetroComponentHolder) (Object) a, (RetroComponentHolder) (Object) b);
	}

	public static boolean sameValues(RetroComponentHolder a, RetroComponentHolder b) {
		Map<RetroComponentType<?>, Object> ca = a.retroapi$components();
		Map<RetroComponentType<?>, Object> cb = b.retroapi$components();
		if (ca.size() != cb.size() || !ComponentSync.nbtEquals(a.retroapi$unknownComponents(),
				b.retroapi$unknownComponents())) {
			return false;
		}
		// Beta NBT uses identity equality, so a freshly copied compound needs a structural check.
		for (Map.Entry<RetroComponentType<?>, Object> entry : ca.entrySet()) {
			Object left = entry.getValue();
			Object right = cb.get(entry.getKey());
			if (left instanceof NbtCompound x && right instanceof NbtCompound y) {
				if (!ComponentSync.nbtEquals(x, y)) {
					return false;
				}
			} else if (!Objects.equals(left, right) || (left == null && !cb.containsKey(entry.getKey()))) {
				return false;
			}
		}
		return true;
	}
}
