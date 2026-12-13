package com.periut.retroapi.world;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * Replacement for the {@code HashMap<Integer, Chunk>} that both chunk caches key by
 * {@code ChunkPos.hashCode(x, z)} = {@code x << 16 | z} (plus sign bits).
 *
 * <p>{@code HashMap} spreads an {@code Integer} key as {@code h ^ h >>> 16}, which for that key is
 * roughly {@code x ^ z}: every chunk on the same diagonal lands in one bucket. A server with a thousand
 * chunks loaded turns those buckets into red-black trees, and {@code getChunk}, which every block read
 * goes through, spent about 15% of the server tick in {@code TreeNode.find}. This map mixes the key
 * properly and probes linearly.
 *
 * <p>Entries are immutable nodes in one array, so a reader on another thread (never sanctioned, but the
 * old map was read the same way) sees each slot's key and value together, and at worst misses an entry
 * that is being moved, as it could miss one in a resizing {@code HashMap}. Iteration walks a copy of the
 * table; removing through the iterator removes from the map.
 */
public final class ChunkKeyMap<V> extends AbstractMap<Integer, V> {

	private static final class Node<V> implements Map.Entry<Integer, V> {
		final int key;
		final V value;

		Node(int key, V value) {
			this.key = key;
			this.value = value;
		}

		@Override public Integer getKey() { return this.key; }
		@Override public V getValue() { return this.value; }
		@Override public V setValue(V value) { throw new UnsupportedOperationException(); }
		@Override public int hashCode() { return this.key ^ (this.value == null ? 0 : this.value.hashCode()); }
		@Override public boolean equals(Object o) {
			return o instanceof Map.Entry<?, ?> e && Integer.valueOf(this.key).equals(e.getKey()) && java.util.Objects.equals(this.value, e.getValue());
		}
	}

	private Node<V>[] table = newTable(64);
	private int size;
	/** The last entry {@link #get(int)} or {@link #has(int)} found: block reads come in runs on one chunk. Dropped on any change. */
	private Node<V> last;

	@SuppressWarnings("unchecked")
	private static <V> Node<V>[] newTable(int n) {
		return (Node<V>[]) new Node[n];
	}

	private static int slot(int key, int mask) {
		int h = key * 0x9E3779B9;
		return (h ^ h >>> 15) & mask;
	}

	public V get(int key) {
		Node<V> l = this.last;
		if (l != null && l.key == key) return l.value;
		Node<V>[] t = this.table;
		int mask = t.length - 1;
		for (int i = slot(key, mask); ; i = i + 1 & mask) {
			Node<V> n = t[i];
			if (n == null) return null;
			if (n.key == key) {
				this.last = n;
				return n.value;
			}
		}
	}

	public boolean has(int key) {
		Node<V> l = this.last;
		if (l != null && l.key == key) return true;
		Node<V>[] t = this.table;
		int mask = t.length - 1;
		for (int i = slot(key, mask); ; i = i + 1 & mask) {
			Node<V> n = t[i];
			if (n == null) return false;
			if (n.key == key) {
				this.last = n;
				return true;
			}
		}
	}

	public V put(int key, V value) {
		this.last = null;
		Node<V>[] t = this.table;
		int mask = t.length - 1;
		int i = slot(key, mask);
		for (Node<V> n; (n = t[i]) != null; i = i + 1 & mask) {
			if (n.key == key) {
				t[i] = new Node<>(key, value);
				return n.value;
			}
		}
		t[i] = new Node<>(key, value);
		if (++this.size * 2 > t.length) {
			this.resize(t.length << 1);
		}
		return null;
	}

	public V remove(int key) {
		this.last = null;
		Node<V>[] t = this.table;
		int mask = t.length - 1;
		int i = slot(key, mask);
		Node<V> found;
		while (true) {
			found = t[i];
			if (found == null) return null;
			if (found.key == key) break;
			i = i + 1 & mask;
		}
		// backward-shift deletion: pull later entries of the run into the gap when they may sit there
		for (int j = i + 1 & mask; t[j] != null; j = j + 1 & mask) {
			int home = slot(t[j].key, mask);
			if ((j - home & mask) >= (j - i & mask)) {
				t[i] = t[j];
				i = j;
			}
		}
		t[i] = null;
		this.size--;
		return found.value;
	}

	private void resize(int n) {
		Node<V>[] old = this.table;
		Node<V>[] t = newTable(n);
		int mask = n - 1;
		for (Node<V> e : old) {
			if (e != null) {
				int i = slot(e.key, mask);
				while (t[i] != null) i = i + 1 & mask;
				t[i] = e;
			}
		}
		this.table = t;
	}

	// ---- Map<Integer, V> ----

	@Override public int size() { return this.size; }
	@Override public boolean isEmpty() { return this.size == 0; }
	@Override public V get(Object key) { return key instanceof Integer k ? this.get(k.intValue()) : null; }
	@Override public boolean containsKey(Object key) { return key instanceof Integer k && this.has(k); }
	@Override public V put(Integer key, V value) { return this.put(key.intValue(), value); }
	@Override public V remove(Object key) { return key instanceof Integer k ? this.remove(k.intValue()) : null; }

	@Override
	public void clear() {
		this.table = newTable(64);
		this.size = 0;
		this.last = null;
	}

	@Override
	public Set<Map.Entry<Integer, V>> entrySet() {
		return new AbstractSet<>() {
			@Override public int size() { return ChunkKeyMap.this.size; }

			@Override
			public Iterator<Map.Entry<Integer, V>> iterator() {
				Node<V>[] snapshot = ChunkKeyMap.this.table.clone();
				return new Iterator<>() {
					private int next = advance(0);
					private Node<V> last;

					private int advance(int i) {
						while (i < snapshot.length && snapshot[i] == null) i++;
						return i;
					}

					@Override public boolean hasNext() { return this.next < snapshot.length; }

					@Override
					public Map.Entry<Integer, V> next() {
						if (this.next >= snapshot.length) throw new NoSuchElementException();
						this.last = snapshot[this.next];
						this.next = advance(this.next + 1);
						return this.last;
					}

					@Override
					public void remove() {
						if (this.last == null) throw new IllegalStateException();
						ChunkKeyMap.this.remove(this.last.key);
						this.last = null;
					}
				};
			}
		};
	}
}
