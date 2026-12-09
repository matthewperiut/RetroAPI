package com.periut.retroapi.component;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;

import java.util.HashSet;
import java.util.Set;
import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.storage.MissingContent;
import java.util.Map;

/** Small nbt helper for the component system: the {@code retroapi:components} sub-tag. */
public final class ComponentNbt {

	private ComponentNbt() {
	}

	/** Writes a stack's components into {@code retroapi:components} (no-op if it has none). */
	@SuppressWarnings("unchecked")
	public static void write(RetroComponentHolder holder, NbtCompound nbt) {
		Map<RetroComponentType<?>, Object> map = holder.retroapi$components();
		NbtCompound unknown = holder.retroapi$unknownComponents();
		if (map.isEmpty() && unknown == null) {
			return;
		}
		NbtCompound components = new NbtCompound();
		// Components of a missing mod first, so a live component of the same id (not possible while the
		// type is unregistered, but cheap to honour) overwrites rather than duplicates it.
		if (unknown != null) {
			for (NbtElement element : unknown.values()) {
				components.put(element.getKey(), element);
			}
		}
		for (Map.Entry<RetroComponentType<?>, Object> entry : map.entrySet()) {
			RetroComponentType<Object> type = (RetroComponentType<Object>) entry.getKey();
			// A null key means RetroComponents.set was called with a still-unassigned type field. The
			// caller's bug, but it must not be fatal: this runs from ItemStack.writeNbt, where an NPE
			// takes down the save of an entire inventory. Skip it loudly instead.
			if (type == null) {
				RetroAPI.LOGGER.error(
					"Skipping a null component type while writing components - a mod called "
						+ "RetroComponents.set(..) with an unregistered/null type", new Throwable("trace"));
				continue;
			}
			type.getSerializer().write(components, type.getId().toString(), entry.getValue());
		}
		if (components.values().isEmpty()) {
			return;
		}
		nbt.put("retroapi:components", components);
	}

	/** Reads {@code retroapi:components} from nbt onto a stack, replacing its components. */
	public static void read(RetroComponentHolder holder, NbtCompound nbt) {
		if (!nbt.contains("retroapi:components")) {
			return;
		}
		NbtCompound components = nbt.getCompound("retroapi:components");
		Map<RetroComponentType<?>, Object> map = holder.retroapi$components();
		map.clear();
		NbtCompound unknown = null;
		for (NbtElement element : components.values()) {
			String key = element.getKey();
			RetroComponentType<?> type = RetroComponents.byId(key);
			if (type != null) {
				map.put(type, type.getSerializer().read(components, key));
			} else {
				// Its mod is not installed: keep the raw nbt so the next write puts it back unchanged.
				if (unknown == null) {
					unknown = new NbtCompound();
				}
				unknown.put(key, element);
				MissingContent.report(MissingContent.Category.COMPONENT, key);
			}
		}
		holder.retroapi$setUnknownComponents(unknown);
	}

	/** The set of keys in a compound. */
	public static Set<String> keys(NbtCompound compound) {
		Set<String> keys = new HashSet<>();
		for (NbtElement element : compound.values()) {
			keys.add(element.getKey());
		}
		return keys;
	}
}
