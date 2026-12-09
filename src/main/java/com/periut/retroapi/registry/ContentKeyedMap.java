package com.periut.retroapi.registry;

import com.periut.retroapi.registry.event.IdRemapCallback;
import net.minecraft.block.Block;
import net.minecraft.item.Item;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * A registry map that takes numeric block (or item) ids but remembers the {@link Block} / {@link Item}
 * object behind the id at registration time, so an entry follows its content when a world's id map or a
 * server's table moves it ({@link IdAssigner}). Ids with nothing registered behind them yet are kept as
 * bare numbers and moved by {@link IdRemapCallback}.
 *
 * <p>Writes happen from {@code initRetro()} only; reads ({@link #get}) are lock-free.
 */
public final class ContentKeyedMap<V> {
	private final IntFunction<Object> resolver;
	private final Map<Object, V> byObject = new IdentityHashMap<>();
	private final Map<Integer, V> byRawId = new HashMap<>();

	private ContentKeyedMap(IntFunction<Object> resolver) {
		// Offline tests may run with Block/Item unable to initialise: treat every id as a bare number then.
		this.resolver = id -> {
			try {
				return resolver.apply(id);
			} catch (LinkageError e) {
				return null;
			}
		};
		IdRemapCallback.EVENT.register(this::remapRawIds);
	}

	/** Keyed by {@code Block.BLOCKS[id]}. */
	public static <V> ContentKeyedMap<V> blocks() {
		return new ContentKeyedMap<>(id -> id >= 0 && id < Block.BLOCKS.length ? Block.BLOCKS[id] : null);
	}

	/** Keyed by {@code Item.ITEMS[id]} (block items included). */
	public static <V> ContentKeyedMap<V> items() {
		return new ContentKeyedMap<>(id -> id >= 0 && id < Item.ITEMS.length ? Item.ITEMS[id] : null);
	}

	/** Puts the value for the content now at {@code id} unless it has one; returns the existing value or null. */
	public synchronized V putIfAbsent(int id, V value) {
		Object key = resolver.apply(id);
		return key != null ? byObject.putIfAbsent(key, value) : byRawId.putIfAbsent(id, value);
	}

	/** The value for the content now at {@code id}, or null. */
	public V get(int id) {
		Object key = resolver.apply(id);
		if (key != null) {
			V value = byObject.get(key);
			if (value != null) {
				return value;
			}
		}
		return byRawId.isEmpty() ? null : byRawId.get(id);
	}

	public boolean containsKey(int id) {
		return get(id) != null;
	}

	private synchronized void remapRawIds(IdRemap remap) {
		if (byRawId.isEmpty()) {
			return;
		}
		Map<Integer, V> moved = new HashMap<>();
		for (Map.Entry<Integer, V> entry : byRawId.entrySet()) {
			moved.put(remap.map(entry.getKey()), entry.getValue());
		}
		byRawId.clear();
		byRawId.putAll(moved);
	}
}
