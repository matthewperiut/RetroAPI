package com.periut.retronetwork.client;

import java.util.LinkedList;
import java.util.ListIterator;

/**
 * {@code ClientWorld.blockResets}, made cheap to walk by index. Vanilla keeps the client's own block writes
 * (falling sand, fluids, predicted digs: each restored 80 ticks later unless the server confirms it) in a
 * {@link LinkedList} and scans it with {@code get(i)} / {@code remove(i--)}, once per tick and once for EVERY
 * block the server sends (block change, each block of a multi-block change, each chunk). {@code get(i)} on a
 * linked list walks from an end, so each scan is O(n^2): right after a join, with a few thousand resets
 * pending, applying one multi-block change took ~0.4 ms and the client fell seconds behind the server.
 *
 * <p>Here {@code get(i)} for the index right after the previous one (and {@code remove} of the element just
 * returned) go through a cached {@link ListIterator}, so those scans are O(n). Any other access, or any other
 * change to the list, drops the cursor and behaves exactly like {@link LinkedList}.
 */
public final class CursorLinkedList<E> extends LinkedList<E> {

	/** Largest size seen, for the timing log. */
	public static volatile int maxSeen;

	private transient ListIterator<E> cursor;
	private transient int cursorMod;
	/** Index {@code cursor.next()} would return. */
	private transient int nextIndex;
	/** Index of the element {@code cursor} last returned, or -1. */
	private transient int lastIndex = -1;

	private boolean cursorValid() {
		return this.cursor != null && this.cursorMod == this.modCount;
	}

	@Override
	public E get(int index) {
		if (cursorValid() && index == this.nextIndex && this.cursor.hasNext()) {
			E e = this.cursor.next();
			this.lastIndex = index;
			this.nextIndex = index + 1;
			return e;
		}
		if (cursorValid() && index == this.lastIndex) {
			// Same element again: step back and forward.
			this.cursor.previous();
			E e = this.cursor.next();
			return e;
		}
		if (index < 0 || index >= size()) return super.get(index); // throws as LinkedList does
		this.cursor = listIterator(index);
		this.cursorMod = this.modCount;
		E e = this.cursor.next();
		this.lastIndex = index;
		this.nextIndex = index + 1;
		return e;
	}

	@Override
	public E remove(int index) {
		if (cursorValid() && index == this.lastIndex) {
			this.cursor.previous();
			E e = this.cursor.next();
			this.cursor.remove();
			this.cursorMod = this.modCount;
			this.nextIndex = index;
			this.lastIndex = -1;
			return e;
		}
		this.cursor = null;
		return super.remove(index);
	}

	@Override
	public boolean add(E e) {
		boolean added = super.add(e);
		if (size() > maxSeen) maxSeen = size();
		return added;
	}
}
