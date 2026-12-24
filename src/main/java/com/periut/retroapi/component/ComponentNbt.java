package com.periut.retroapi.component;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.storage.MissingContent;
import com.periut.retroapi.storage.SidecarIo;
import net.minecraft.nbt.NbtByte;
import net.minecraft.nbt.NbtByteArray;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLong;
import net.minecraft.nbt.NbtShort;
import net.minecraft.nbt.NbtString;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Small nbt helper for the component system: the {@code retroapi:components} sub-tag. */
public final class ComponentNbt {

	private ComponentNbt() {
	}

	/** Copy into a fresh stack without sharing mutable NBT with the source. */
	public static void copyTo(RetroComponentHolder target, Map<RetroComponentType<?>, Object> components,
			NbtCompound unknown) {
		if (unknown != null) {
			target.retroapi$setUnknownComponents(copy(unknown));
		}
		if (components != null && !components.isEmpty()) {
			Map<RetroComponentType<?>, Object> copied = new HashMap<>();
			components.forEach((type, value) ->
				copied.put(type, value instanceof NbtCompound tag ? copy(tag) : value));
			target.retroapi$setComponents(copied);
		}
	}

	/** Copy beta tags directly, avoiding a serialization round trip on every stack copy. */
	public static NbtCompound copy(NbtCompound tag) {
		NbtCompound result = new NbtCompound();
		result.setKey(tag.getKey());
		for (NbtElement child : tag.values()) {
			result.put(child.getKey(), copyElement(child));
		}
		return result;
	}

	private static NbtElement copyElement(NbtElement tag) {
		if (tag instanceof NbtCompound compound) {
			return copy(compound);
		}
		if (tag instanceof NbtList list) {
			NbtList result = new NbtList();
			for (int i = 0; i < list.size(); i++) {
				result.add(copyElement(list.get(i)));
			}
			return result;
		}
		if (tag instanceof NbtByteArray bytes) return new NbtByteArray(bytes.value.clone());
		if (tag instanceof NbtByte v) return new NbtByte(v.value);
		if (tag instanceof NbtShort v) return new NbtShort(v.value);
		if (tag instanceof NbtInt v) return new NbtInt(v.value);
		if (tag instanceof NbtLong v) return new NbtLong(v.value);
		if (tag instanceof NbtFloat v) return new NbtFloat(v.value);
		if (tag instanceof NbtDouble v) return new NbtDouble(v.value);
		if (tag instanceof NbtString v) return new NbtString(v.value);
		// Let installed extensions handle any additional tag types through their codecs.
		try {
			return SidecarIo.deepCopy(tag);
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to copy component NBT", e);
		}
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
