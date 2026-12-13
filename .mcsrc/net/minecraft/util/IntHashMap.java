package net.minecraft.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class IntHashMap<V> {
	private transient IntHashMapEntry<V>[] table;
	private transient int size;
	private int threshold;
	private final float loadFactor = 0.75F;
	private transient volatile int modCount;

	public IntHashMap() {
		this.threshold = 12;
		this.table = new IntHashMapEntry[16];
	}

	private static int hash(int key) {
		key ^= key >>> 20 ^ key >>> 12;
		return key ^ key >>> 7 ^ key >>> 4;
	}

	private static int indexOf(int hash, int arrayLength) {
		return hash & arrayLength - 1;
	}

	public V get(int key) {
		int i = hash(key);

		for (IntHashMapEntry intHashMapEntry = this.table[indexOf(i, this.table.length)]; intHashMapEntry != null; intHashMapEntry = intHashMapEntry.next) {
			if (intHashMapEntry.key == key) {
				return intHashMapEntry.value;
			}
		}

		return null;
	}

	@Environment(EnvType.SERVER)
	public boolean containsKey(int key) {
		return this.getEntry(key) != null;
	}

	@Environment(EnvType.SERVER)
	final IntHashMapEntry<V> getEntry(int key) {
		int i = hash(key);

		for (IntHashMapEntry intHashMapEntry = this.table[indexOf(i, this.table.length)]; intHashMapEntry != null; intHashMapEntry = intHashMapEntry.next) {
			if (intHashMapEntry.key == key) {
				return intHashMapEntry;
			}
		}

		return null;
	}

	public void put(int key, V value) {
		int i = hash(key);
		int j = indexOf(i, this.table.length);

		for (IntHashMapEntry intHashMapEntry = this.table[j]; intHashMapEntry != null; intHashMapEntry = intHashMapEntry.next) {
			if (intHashMapEntry.key == key) {
				intHashMapEntry.value = (V)value;
			}
		}

		this.modCount++;
		this.addEntry(i, key, (V)value, j);
	}

	private void resize(int size) {
		IntHashMapEntry[] intHashMapEntrys2 = this.table;
		int i = intHashMapEntrys2.length;
		if (i == 1073741824) {
			this.threshold = Integer.MAX_VALUE;
		} else {
			IntHashMapEntry[] intHashMapEntrys4 = new IntHashMapEntry[size];
			this.transfer(intHashMapEntrys4);
			this.table = intHashMapEntrys4;
			this.threshold = (int)(size * this.loadFactor);
		}
	}

	private void transfer(IntHashMapEntry<V>[] entryArray) {
		IntHashMapEntry[] intHashMapEntrys = this.table;
		int i = entryArray.length;

		for (int j = 0; j < intHashMapEntrys.length; j++) {
			IntHashMapEntry intHashMapEntry5 = intHashMapEntrys[j];
			if (intHashMapEntry5 != null) {
				intHashMapEntrys[j] = null;

				while (true) {
					IntHashMapEntry intHashMapEntry6 = intHashMapEntry5.next;
					int k = indexOf(intHashMapEntry5.hash, i);
					intHashMapEntry5.next = entryArray[k];
					entryArray[k] = intHashMapEntry5;
					intHashMapEntry5 = intHashMapEntry6;
					if (intHashMapEntry5 == null) {
						break;
					}
				}
			}
		}
	}

	public V remove(int key) {
		IntHashMapEntry intHashMapEntry = this.removeEntry(key);
		return intHashMapEntry == null ? null : intHashMapEntry.value;
	}

	final IntHashMapEntry<V> removeEntry(int key) {
		int i = hash(key);
		int j = indexOf(i, this.table.length);
		IntHashMapEntry intHashMapEntry4 = this.table[j];
		IntHashMapEntry intHashMapEntry5 = intHashMapEntry4;

		while (intHashMapEntry5 != null) {
			IntHashMapEntry intHashMapEntry6 = intHashMapEntry5.next;
			if (intHashMapEntry5.key == key) {
				this.modCount++;
				this.size--;
				if (intHashMapEntry4 == intHashMapEntry5) {
					this.table[j] = intHashMapEntry6;
				} else {
					intHashMapEntry4.next = intHashMapEntry6;
				}

				return intHashMapEntry5;
			}

			intHashMapEntry4 = intHashMapEntry5;
			intHashMapEntry5 = intHashMapEntry6;
		}

		return intHashMapEntry5;
	}

	public void clear() {
		this.modCount++;
		IntHashMapEntry[] intHashMapEntrys = this.table;

		for (int i = 0; i < intHashMapEntrys.length; i++) {
			intHashMapEntrys[i] = null;
		}

		this.size = 0;
	}

	private void addEntry(int hash, int key, V value, int index) {
		IntHashMapEntry intHashMapEntry = this.table[index];
		this.table[index] = new IntHashMapEntry<>(hash, key, (V)value, intHashMapEntry);
		if (this.size++ >= this.threshold) {
			this.resize(2 * this.table.length);
		}
	}
}
