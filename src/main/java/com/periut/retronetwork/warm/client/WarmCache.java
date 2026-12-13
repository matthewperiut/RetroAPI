package com.periut.retronetwork.warm.client;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Client cache of warm inventories, by position. Main thread only. */
public final class WarmCache {

	private WarmCache() {}

	public static final class Entry {
		public final int x, y, z, blockId;
		public final String gui;
		public final NbtCompound nbt;
		/** Client tick it arrived (catch-up simulation starts here). */
		public final int received;
		int near;

		Entry(int x, int y, int z, int blockId, String gui, NbtCompound nbt, int now) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.blockId = blockId;
			this.gui = gui;
			this.nbt = nbt;
			this.received = now;
			this.near = now;
		}
	}

	private static final Map<Long, Entry> MAP = new HashMap<>();

	private static long key(int x, int y, int z) {
		return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
	}

	static void put(int x, int y, int z, int blockId, String gui, NbtCompound nbt, int now) {
		MAP.put(key(x, y, z), new Entry(x, y, z, blockId, gui, nbt, now));
	}

	static void drop(int x, int y, int z) {
		MAP.remove(key(x, y, z));
	}

	public static Entry get(int x, int y, int z) {
		return MAP.get(key(x, y, z));
	}

	public static int size() {
		return MAP.size();
	}

	static void clear() {
		MAP.clear();
	}

	/** Entries within the server's radius stay fresh; others go {@code keepTicks} after the player left. */
	static void tick(PlayerEntity player, int radius, int keepTicks, int now) {
		if (player == null) return;
		double r2 = (radius + 1.0) * (radius + 1.0);
		for (Iterator<Entry> it = MAP.values().iterator(); it.hasNext(); ) {
			Entry e = it.next();
			double dx = e.x + 0.5 - player.x, dy = e.y + 0.5 - (player.boundingBox.minY + 1.0), dz = e.z + 0.5 - player.z;
			if (dx * dx + dy * dy + dz * dz <= r2) {
				e.near = now;
			} else if (now - e.near > keepTicks) {
				it.remove();
			}
		}
	}
}
