package net.minecraft.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.SERVER)
public class LongObjectHashMap<V> {
	private transient LongObjectHashMapEntry<V>[] entries;
	private transient int size;
	private int capacity;
	private final float loadFactor = 0.75F;
	private transient volatile int modCount;

	public LongObjectHashMap() {
		this.capacity = 12;
		this.entries = new LongObjectHashMapEntry[16];
	}

	private static int hash(long key) {
		return hash((int)(key ^ key >>> 32));
	}

	private static int hash(int key) {
		key ^= key >>> 20 ^ key >>> 12;
		return key ^ key >>> 7 ^ key >>> 4;
	}

	private static int indexOf(int hash, int arrayLength) {
		return hash & arrayLength - 1;
	}

	public V get(long key) {
		int i = hash(key);

		for (LongObjectHashMapEntry longObjectHashMapEntry = this.entries[indexOf(i, this.entries.length)];
			longObjectHashMapEntry != null;
			longObjectHashMapEntry = longObjectHashMapEntry.next
		) {
			if (longObjectHashMapEntry.key == key) {
				return longObjectHashMapEntry.value;
			}
		}

		return null;
	}

	public void put(long key, V value) {
		int i = hash(key);
		int j = indexOf(i, this.entries.length);

		for (LongObjectHashMapEntry longObjectHashMapEntry = this.entries[j]; longObjectHashMapEntry != null; longObjectHashMapEntry = longObjectHashMapEntry.next) {
			if (longObjectHashMapEntry.key == key) {
				longObjectHashMapEntry.value = (V)value;
			}
		}

		this.modCount++;
		this.addEntry(i, key, (V)value, j);
	}

	private void resize(int size) {
		LongObjectHashMapEntry[] longObjectHashMapEntrys2 = this.entries;
		int i = longObjectHashMapEntrys2.length;
		if (i == 1073741824) {
			this.capacity = Integer.MAX_VALUE;
		} else {
			LongObjectHashMapEntry[] longObjectHashMapEntrys4 = new LongObjectHashMapEntry[size];
			this.transfer(longObjectHashMapEntrys4);
			this.entries = longObjectHashMapEntrys4;
			this.capacity = (int)(size * this.loadFactor);
		}
	}

	private void transfer(LongObjectHashMapEntry<V>[] entryArray) {
		LongObjectHashMapEntry[] longObjectHashMapEntrys = this.entries;
		int i = entryArray.length;

		for (int j = 0; j < longObjectHashMapEntrys.length; j++) {
			LongObjectHashMapEntry longObjectHashMapEntry5 = longObjectHashMapEntrys[j];
			if (longObjectHashMapEntry5 != null) {
				longObjectHashMapEntrys[j] = null;

				while (true) {
					LongObjectHashMapEntry longObjectHashMapEntry6 = longObjectHashMapEntry5.next;
					int k = indexOf(longObjectHashMapEntry5.hash, i);
					longObjectHashMapEntry5.next = entryArray[k];
					entryArray[k] = longObjectHashMapEntry5;
					longObjectHashMapEntry5 = longObjectHashMapEntry6;
					if (longObjectHashMapEntry5 == null) {
						break;
					}
				}
			}
		}
	}

	public V remove(long key) {
		LongObjectHashMapEntry longObjectHashMapEntry = this.removeEntry(key);
		return longObjectHashMapEntry == null ? null : longObjectHashMapEntry.value;
	}

	final LongObjectHashMapEntry<V> removeEntry(long key) {
		int i = hash(key);
		int j = indexOf(i, this.entries.length);
		LongObjectHashMapEntry longObjectHashMapEntry4 = this.entries[j];
		LongObjectHashMapEntry longObjectHashMapEntry5 = longObjectHashMapEntry4;

		while (longObjectHashMapEntry5 != null) {
			LongObjectHashMapEntry longObjectHashMapEntry6 = longObjectHashMapEntry5.next;
			if (longObjectHashMapEntry5.key == key) {
				this.modCount++;
				this.size--;
				if (longObjectHashMapEntry4 == longObjectHashMapEntry5) {
					this.entries[j] = longObjectHashMapEntry6;
				} else {
					longObjectHashMapEntry4.next = longObjectHashMapEntry6;
				}

				return longObjectHashMapEntry5;
			}

			longObjectHashMapEntry4 = longObjectHashMapEntry5;
			longObjectHashMapEntry5 = longObjectHashMapEntry6;
		}

		return longObjectHashMapEntry5;
	}

	private void addEntry(int hash, long key, V value, int index) {
		LongObjectHashMapEntry longObjectHashMapEntry = this.entries[index];
		this.entries[index] = new LongObjectHashMapEntry<>(hash, key, (V)value, longObjectHashMapEntry);
		if (this.size++ >= this.capacity) {
			this.resize(2 * this.entries.length);
		}
	}
}
