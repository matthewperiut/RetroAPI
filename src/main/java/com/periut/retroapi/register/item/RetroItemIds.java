package com.periut.retroapi.register.item;

import net.minecraft.item.Item;

import java.util.HashSet;
import java.util.Set;

/**
 * Central allocator for placeholder item ids.
 *
 * <p>Registering an item is inherently circular. Vanilla's {@code Item(int)} constructor writes
 * {@code this} into {@code Item.ITEMS[256 + id]}, so you must hand the constructor a free slot - but
 * the only way to find a free slot is to read that same array. RetroAPI bridges the two with a
 * temporary <em>placeholder</em> id at construction time; the real, world-stable id is assigned
 * later by {@link com.periut.retroapi.registry.IdAssigner} when a world loads.
 *
 * <p>The hazard is the window between "scan {@code Item.ITEMS} for a free slot" and "the constructor
 * stores into it": a second item constructed inside that window (a subclass constructor chain, class
 * initialization) can pick the SAME slot and silently overwrite the first (vanilla prints
 * {@code CONFLICT @ <id>}), surfacing later as an intermittent {@link NullPointerException}.
 *
 * <p>So every slot handed out is recorded in {@link #RESERVED} and never handed out again, even
 * before the constructor has run, and allocation is synchronized. The {@link RetroItemAccess#AUTO_ID}
 * sentinel goes further by allocating from <em>inside</em> the constructor.
 */
public final class RetroItemIds {
	private RetroItemIds() {}

	/**
	 * Raw {@code Item.ITEMS} index of the first slot we hand out. Item ids carry a +256 offset, so
	 * this corresponds to item id 2000 - just above vanilla's highest items, the music discs, which
	 * sit at item ids 2000/2001 ({@code Item.ITEMS[2256]}/{@code [2257]}) and are skipped by the
	 * null check below.
	 */
	private static final int FIRST_SLOT = 2000 + 256;

	private static final Set<Integer> RESERVED = new HashSet<>();

	/**
	 * Reserve and return a free placeholder item id - the value to pass to {@code Item(int)} or
	 * {@code super(int)}. The constructor will store the item at {@code Item.ITEMS[256 + id]}.
	 *
	 * <p>Synchronized and reservation-tracked, so two allocations - even reentrant or on different
	 * threads - can never collide on a slot regardless of when their constructors run.
	 */
	public static synchronized int allocate() {
		Item[] byId = Item.ITEMS;
		for (int i = FIRST_SLOT; i < byId.length; i++) {
			if (byId[i] == null && !RESERVED.contains(i)) {
				RESERVED.add(i);
				return i - 256;
			}
		}
		throw new RuntimeException("No more placeholder item IDs available");
	}
}
