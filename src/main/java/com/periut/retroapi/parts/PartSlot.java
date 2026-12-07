package com.periut.retroapi.parts;

import com.periut.retroapi.util.RetroDirection;

/**
 * Where a {@link Part} sits inside a {@link PartHost}: against one of the six faces, or in the centre.
 *
 * <p>A BuildCraft pipe is a {@link #CENTER} part. A RedPower wire or cover lying on the floor of a block is a
 * {@link #DOWN} part. The ordinal is the saved form and matches vanilla's face index (0 down, 1 up, 2 north,
 * 3 south, 4 west, 5 east), with the centre as 6. Never reorder.
 */
public enum PartSlot {
	DOWN, UP, NORTH, SOUTH, WEST, EAST, CENTER;

	private static final PartSlot[] VALUES = values();

	/** The face this slot lies against, or null for {@link #CENTER}. */
	public RetroDirection direction() {
		return this == CENTER ? null : RetroDirection.fromFace(ordinal());
	}

	/** The slot lying against a face. */
	public static PartSlot of(RetroDirection face) {
		return VALUES[face.face()];
	}

	/** The slot for a saved index, or null if it is out of range. */
	public static PartSlot byIndex(int index) {
		return index >= 0 && index < VALUES.length ? VALUES[index] : null;
	}
}
