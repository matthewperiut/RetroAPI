package com.periut.retroapi.storage;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * An {@code int -> int} hash map that stores eight bytes per entry and never boxes on the primitive
 * calls. A chunk in a modded world carries hundreds of these entries (one per block with an id above
 * 255), and a {@code HashMap<Integer, Integer>} spends about eighty bytes on each.
 *
 * <p>It is still a {@code Map<Integer, Integer>} for the code that walks it when a chunk is saved or
 * sent; {@link #entrySet()} is a read-only snapshot. Keys may be any int but {@code Integer.MIN_VALUE}.
 * Open addressing with linear probing; keys and values share one array so a reader on another thread
 * sees one consistent table.
 */
public final class IntIntMap extends AbstractMap<Integer, Integer> {

	private static final int EMPTY = Integer.MIN_VALUE;

	/** {@code [key, value]} pairs, a power of two of them; null until the first put. */
	private int[] table;
	private int size;

	private static int slot(int key, int mask) {
		int h = key * 0x9E3779B9;
		return (h ^ h >>> 16) & mask;
	}

	public int get(int key, int fallback) {
		int[] t = this.table;
		if (t == null) {
			return fallback;
		}
		int mask = (t.length >> 1) - 1;
		for (int i = slot(key, mask); ; i = i + 1 & mask) {
			int k = t[i << 1];
			if (k == key) {
				return t[(i << 1) + 1];
			}
			if (k == EMPTY) {
				return fallback;
			}
		}
	}

	public boolean has(int key) {
		int[] t = this.table;
		if (t == null) {
			return false;
		}
		int mask = (t.length >> 1) - 1;
		for (int i = slot(key, mask); ; i = i + 1 & mask) {
			int k = t[i << 1];
			if (k == key) {
				return true;
			}
			if (k == EMPTY) {
				return false;
			}
		}
	}

	/** Stores a value; returns whether the key was new. */
	public boolean set(int key, int value) {
		if (key == EMPTY) {
			throw new IllegalArgumentException("key");
		}
		if (this.table == null || (this.size + 1) * 3 > (this.table.length >> 1) * 2) {
			this.grow();
		}
		int[] t = this.table;
		int mask = (t.length >> 1) - 1;
		for (int i = slot(key, mask); ; i = i + 1 & mask) {
			int k = t[i << 1];
			if (k == key) {
				t[(i << 1) + 1] = value;
				return false;
			}
			if (k == EMPTY) {
				t[(i << 1) + 1] = value;
				t[i << 1] = key;
				this.size++;
				return true;
			}
		}
	}

	/** Removes a key; returns whether it was there. */
	public boolean delete(int key) {
		int[] t = this.table;
		if (t == null) {
			return false;
		}
		int mask = (t.length >> 1) - 1;
		int i = slot(key, mask);
		while (t[i << 1] != key) {
			if (t[i << 1] == EMPTY) {
				return false;
			}
			i = i + 1 & mask;
		}
		// Close the gap: move back every later entry of the run that may sit earlier.
		for (int j = i + 1 & mask; t[j << 1] != EMPTY; j = j + 1 & mask) {
			int home = slot(t[j << 1], mask);
			if ((j - home & mask) >= (j - i & mask)) {
				t[(i << 1) + 1] = t[(j << 1) + 1];
				t[i << 1] = t[j << 1];
				i = j;
			}
		}
		t[i << 1] = EMPTY;
		this.size--;
		return true;
	}

	private void grow() {
		int[] old = this.table;
		int[] t = new int[old == null ? 16 : old.length << 1];
		for (int i = 0; i < t.length; i += 2) {
			t[i] = EMPTY;
		}
		int mask = (t.length >> 1) - 1;
		if (old != null) {
			for (int o = 0; o < old.length; o += 2) {
				if (old[o] != EMPTY) {
					int i = slot(old[o], mask);
					while (t[i << 1] != EMPTY) {
						i = i + 1 & mask;
					}
					t[i << 1] = old[o];
					t[(i << 1) + 1] = old[o + 1];
				}
			}
		}
		this.table = t;
	}

	/** How many values match, without boxing or allocating. */
	public int countValues(java.util.function.IntPredicate test) {
		int[] t = this.table;
		int n = 0;
		for (int i = 0; t != null && i < t.length; i += 2) {
			if (t[i] != EMPTY && test.test(t[i + 1])) {
				n++;
			}
		}
		return n;
	}

	/** Every key, in no particular order. */
	public int[] keys() {
		int[] keys = new int[this.size];
		int[] t = this.table;
		int n = 0;
		for (int i = 0; t != null && i < t.length && n < keys.length; i += 2) {
			if (t[i] != EMPTY) {
				keys[n++] = t[i];
			}
		}
		return n == keys.length ? keys : Arrays.copyOf(keys, n);
	}

	// ---- Map<Integer, Integer>, for the callers that save and send chunks ----

	@Override
	public int size() {
		return this.size;
	}

	@Override
	public boolean isEmpty() {
		return this.size == 0;
	}

	@Override
	public boolean containsKey(Object key) {
		return key instanceof Integer k && this.has(k);
	}

	@Override
	public Integer get(Object key) {
		return key instanceof Integer k && this.has(k) ? this.get(k, 0) : null;
	}

	@Override
	public Integer getOrDefault(Object key, Integer fallback) {
		return key instanceof Integer k && this.has(k) ? Integer.valueOf(this.get(k, 0)) : fallback;
	}

	@Override
	public Integer put(Integer key, Integer value) {
		Integer old = this.get((Object) key);
		this.set(key, value);
		return old;
	}

	@Override
	public Integer remove(Object key) {
		Integer old = this.get(key);
		if (old != null) {
			this.delete((Integer) key);
		}
		return old;
	}

	@Override
	public void clear() {
		this.table = null;
		this.size = 0;
	}

	/** A read-only snapshot: changing the map while walking it is safe, and does not show up in the walk. */
	@Override
	public Set<Map.Entry<Integer, Integer>> entrySet() {
		int[] keys = this.keys();
		return new AbstractSet<>() {
			@Override
			public int size() {
				return keys.length;
			}

			@Override
			public Iterator<Map.Entry<Integer, Integer>> iterator() {
				return new Iterator<>() {
					private int next;

					@Override
					public boolean hasNext() {
						return this.next < keys.length;
					}

					@Override
					public Map.Entry<Integer, Integer> next() {
						int key = keys[this.next++];
						return new SimpleImmutableEntry<>(key, IntIntMap.this.get(key, 0));
					}
				};
			}
		};
	}
}
