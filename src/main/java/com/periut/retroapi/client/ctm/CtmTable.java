package com.periut.retroapi.client.ctm;

/**
 * Neighbour bit masks to tile indices, for the connected-texture methods. Pure Java (no game classes), so
 * the offline self-check can run it.
 *
 * <p>A face is seen in its own 2D frame: left/right along the face's "right" axis, down/up along its "up"
 * axis (see {@link CtmRule}). The four edge neighbours and the four corner neighbours are bits of one byte.
 * A corner bit only matters when both edges beside it are connected, so the caller only reads a corner block
 * when it has to.
 *
 * <p>The 47-tile table is OptiFine's (the tile numbering every CTM pack uses: tile {@code i} is
 * {@code i.png}, or index {@code i} of the old 12-wide {@code ctm.png} layout). It is generated once from
 * OptiFine 1.2.5's {@code getConnectedTextureCtm} decision list, so it matches that renderer tile for tile.
 */
public final class CtmTable {
	private CtmTable() {}

	public static final int LEFT = 1, RIGHT = 2, DOWN = 4, UP = 8;
	public static final int UP_LEFT = 16, UP_RIGHT = 32, DOWN_LEFT = 64, DOWN_RIGHT = 128;

	/** Mask (the eight bits above) to tile 0..46 for {@code method=ctm}. */
	private static final byte[] CTM = new byte[256];

	static {
		for (int mask = 0; mask < 256; mask++) {
			CTM[mask] = (byte) optifineCtm(mask);
		}
	}

	public static int ctm(int mask) {
		return CTM[mask & 0xFF];
	}

	/** {@code method=horizontal} (and {@code vertical} with down/up for left/right): 0 left end, 1 middle, 2 right end, 3 alone. */
	public static int line(boolean before, boolean after) {
		return before ? (after ? 1 : 2) : (after ? 0 : 3);
	}

	/** OptiFine 1.2.5 ConnectedTextures.getConnectedTextureCtm, with its border/edge arrays as mask bits. */
	private static int optifineCtm(int mask) {
		boolean b0 = (mask & LEFT) != 0, b1 = (mask & RIGHT) != 0, b2 = (mask & DOWN) != 0, b3 = (mask & UP) != 0;
		// OptiFine's "edges" are corners that do NOT connect.
		boolean e0 = (mask & DOWN_RIGHT) == 0, e1 = (mask & DOWN_LEFT) == 0;
		boolean e2 = (mask & UP_RIGHT) == 0, e3 = (mask & UP_LEFT) == 0;
		int index = 0;
		if (b0 & !b1 & !b2 & !b3) index = 3;
		else if (!b0 & b1 & !b2 & !b3) index = 1;
		else if (!b0 & !b1 & b2 & !b3) index = 12;
		else if (!b0 & !b1 & !b2 & b3) index = 36;
		else if (b0 & b1 & !b2 & !b3) index = 2;
		else if (!b0 & !b1 & b2 & b3) index = 24;
		else if (b0 & !b1 & b2 & !b3) index = 15;
		else if (b0 & !b1 & !b2 & b3) index = 39;
		else if (!b0 & b1 & b2 & !b3) index = 13;
		else if (!b0 & b1 & !b2 & b3) index = 37;
		else if (!b0 & b1 & b2 & b3) index = 25;
		else if (b0 & !b1 & b2 & b3) index = 27;
		else if (b0 & b1 & !b2 & b3) index = 38;
		else if (b0 & b1 & b2 & !b3) index = 14;
		else if (b0 & b1 & b2 & b3) index = 26;

		if (index == 13 && e0) index = 4;
		if (index == 15 && e1) index = 5;
		if (index == 37 && e2) index = 16;
		if (index == 39 && e3) index = 17;
		if (index == 14 && e0 && e1) index = 7;
		if (index == 25 && e0 && e2) index = 6;
		if (index == 27 && e3 && e1) index = 19;
		if (index == 38 && e3 && e2) index = 18;
		if (index == 14 && !e0 && e1) index = 31;
		if (index == 25 && e0 && !e2) index = 30;
		if (index == 27 && !e3 && e1) index = 41;
		if (index == 38 && e3 && !e2) index = 40;
		if (index == 14 && e0 && !e1) index = 29;
		if (index == 25 && !e0 && e2) index = 28;
		if (index == 27 && e3 && !e1) index = 43;
		if (index == 38 && !e3 && e2) index = 42;
		if (index == 26) {
			if (e0 && e1 && e2 && e3) index = 46;
			else if (!e0 && e1 && e2 && e3) index = 9;
			else if (e0 && !e1 && e2 && e3) index = 21;
			else if (e0 && e1 && !e2 && e3) index = 8;
			else if (e0 && e1 && e2 && !e3) index = 20;
			else if (e0 && e1 && !e2 && !e3) index = 11;
			else if (!e0 && !e1 && e2 && e3) index = 22;
			else if (!e0 && e1 && !e2 && e3) index = 23;
			else if (e0 && !e1 && e2 && !e3) index = 10;
			else if (e0 && !e1 && !e2 && e3) index = 34;
			else if (!e0 && e1 && e2 && !e3) index = 35;
			else if (e0 && !e1 && !e2 && !e3) index = 32;
			else if (!e0 && e1 && !e2 && !e3) index = 33;
			else if (!e0 && !e1 && e2 && !e3) index = 44;
			else if (!e0 && !e1 && !e2 && e3) index = 45;
		}
		return index;
	}
}
