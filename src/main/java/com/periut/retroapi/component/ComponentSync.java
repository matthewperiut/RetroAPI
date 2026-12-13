package com.periut.retroapi.component;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Whether two stacks carry the same RetroAPI components, for slot-change detection. Beta resends a
 * slot only when id, count or damage change, so a component-only change (an EE2 tool's charge level,
 * ...) never reached the client. The sync hooks add this check.
 *
 * <p>Must not report a difference for equal data, or the slot is resent every tick: values without a
 * value-based {@code equals} (beta's nbt classes compare by identity, and copy-on-write mods build a
 * fresh compound on every write) fall back to comparing their serialised form structurally.</p>
 */
public final class ComponentSync {
	/** Kill switch for A/B tests: {@code -Dretroapi.componentSlotSync=false} restores beta's id/count/damage-only check. */
	public static final boolean ENABLED = !"false".equals(System.getProperty("retroapi.componentSlotSync"));

	private ComponentSync() {
	}

	public static boolean sameComponents(ItemStack a, ItemStack b) {
		if (!ENABLED || a == null || b == null || a == b) {
			return true;
		}
		RetroComponentHolder ha = (RetroComponentHolder) (Object) a;
		RetroComponentHolder hb = (RetroComponentHolder) (Object) b;
		Map<RetroComponentType<?>, Object> ca = ha.retroapi$components();
		Map<RetroComponentType<?>, Object> cb = hb.retroapi$components();
		// Fast path: the tracked copy shares the value objects, so unchanged stacks match here.
		if (ha.retroapi$unknownComponents() == hb.retroapi$unknownComponents() && ca.equals(cb)) {
			return true;
		}
		// Slow path (a real change, or equal data in fresh objects): compare what would go on the wire.
		NbtCompound na = new NbtCompound();
		NbtCompound nb = new NbtCompound();
		ComponentNbt.write(ha, na);
		ComponentNbt.write(hb, nb);
		return nbtEquals(na, nb);
	}

	/** Structural nbt equality (beta's nbt classes have no equals, and compound key order is unstable). */
	public static boolean nbtEquals(NbtElement a, NbtElement b) {
		if (a == b) {
			return true;
		}
		if (a == null || b == null || a.getType() != b.getType()) {
			return false;
		}
		if (a instanceof NbtCompound) {
			Map<String, NbtElement> ma = byKey((NbtCompound) a);
			Map<String, NbtElement> mb = byKey((NbtCompound) b);
			if (!ma.keySet().equals(mb.keySet())) {
				return false;
			}
			for (Map.Entry<String, NbtElement> e : ma.entrySet()) {
				if (!nbtEquals(e.getValue(), mb.get(e.getKey()))) {
					return false;
				}
			}
			return true;
		}
		if (a instanceof NbtList) {
			NbtList la = (NbtList) a;
			NbtList lb = (NbtList) b;
			if (la.size() != lb.size()) {
				return false;
			}
			for (int i = 0; i < la.size(); i++) {
				if (!nbtEquals(la.get(i), lb.get(i))) {
					return false;
				}
			}
			return true;
		}
		return Arrays.equals(bytes(a), bytes(b));
	}

	private static Map<String, NbtElement> byKey(NbtCompound c) {
		Map<String, NbtElement> m = new HashMap<>();
		for (NbtElement e : c.values()) {
			m.put(e.getKey(), e);
		}
		return m;
	}

	private static byte[] bytes(NbtElement e) {
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try {
			NbtElement.writeTag(e, new DataOutputStream(bos));
		} catch (IOException ex) {
			return new byte[0];
		}
		return bos.toByteArray();
	}
}
