package com.periut.retroapi.component.test;

import com.periut.retroapi.component.ComponentSync;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

/**
 * Slot-sync component comparison: equal data in fresh nbt objects must compare equal (or a
 * copy-on-write component would be resent every tick), any real change must not.
 */
public final class ComponentSyncTest {
	private static int checks;

	public static void main(String[] args) {
		check(ComponentSync.nbtEquals(tag(10, 0, "a", "b"), tag(10, 0, "a", "b")), "equal fresh compounds");
		check(ComponentSync.nbtEquals(tag(10, 0, "a", "b"), tagReversed(10, 0, "a", "b")), "insertion order ignored");
		check(!ComponentSync.nbtEquals(tag(10, 0, "a", "b"), tag(0, 1, "a", "b")), "charge level change");
		check(!ComponentSync.nbtEquals(tag(10, 0, "a", "b"), tag(10, 0, "b", "a")), "list order change");
		check(!ComponentSync.nbtEquals(tag(10, 0, "a", "b"), tag(10, 0, "a")), "list size change");
		NbtCompound extra = tag(10, 0, "a", "b");
		extra.putBoolean("init", true);
		check(!ComponentSync.nbtEquals(tag(10, 0, "a", "b"), extra), "added key");
		NbtCompound bytes1 = new NbtCompound();
		bytes1.putByteArray("x", new byte[] {1, 2});
		NbtCompound bytes2 = new NbtCompound();
		bytes2.putByteArray("x", new byte[] {1, 2});
		check(ComponentSync.nbtEquals(bytes1, bytes2), "equal byte arrays");
		bytes2.putByteArray("x", new byte[] {1, 3});
		check(!ComponentSync.nbtEquals(bytes1, bytes2), "different byte arrays");
		System.out.println("ComponentSyncTest: " + checks + " checks passed");
	}

	private static NbtCompound tag(int ticks, int level, String... list) {
		NbtCompound c = new NbtCompound();
		c.putShort("chargeTicks", (short) ticks);
		c.putShort("chargeLevel", (short) level);
		c.put("list", list(list));
		return c;
	}

	private static NbtCompound tagReversed(int ticks, int level, String... list) {
		NbtCompound c = new NbtCompound();
		c.put("list", list(list));
		c.putShort("chargeLevel", (short) level);
		c.putShort("chargeTicks", (short) ticks);
		return c;
	}

	private static NbtList list(String... values) {
		NbtList l = new NbtList();
		for (String v : values) {
			NbtCompound e = new NbtCompound();
			e.putString("v", v);
			l.add(e);
		}
		return l;
	}

	private static void check(boolean ok, String what) {
		checks++;
		if (!ok) {
			throw new AssertionError("ComponentSyncTest failed: " + what);
		}
	}
}
