package com.periut.retroapi.client.ctm;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.world.BlockView;

/**
 * A resolved connected-texture rule: sprite ids and block ids only, so picking a face's sprite is a handful of
 * {@code getBlockId} reads and one table lookup, with no allocation. Immutable once built; read concurrently
 * by RetroDragon's mesher threads.
 *
 * <p>Each face is seen in its own frame, the one OptiFine (and beta's own UVs) use: tile left/right runs along
 * {@link #RX}, tile down/up along {@link #UX}, and {@link #NX} points out of the face.
 */
@Environment(EnvType.CLIENT)
final class CtmRule {
	// Per vanilla face (0 bottom, 1 top, 2 -Z, 3 +Z, 4 -X, 5 +X): the tile's right, up and outward directions.
	static final int[] RX = {1, 1, -1, 1, 0, 0}, RY = {0, 0, 0, 0, 0, 0}, RZ = {0, 0, 0, 0, 1, -1};
	static final int[] UX = {0, 0, 0, 0, 0, 0}, UY = {0, 0, 1, 1, 1, 1}, UZ = {-1, -1, 0, 0, 0, 0};
	static final int[] NX = {0, 0, 0, 0, -1, 1}, NY = {-1, 1, 0, 0, 0, 0}, NZ = {0, 0, -1, 1, 0, 0};

	final int method;
	final int faces;
	final int metadata;
	final int connect;
	final boolean innerSeams;
	/** Final sprite per tile; -1 means "the face's own sprite" ({@code <default>}). */
	final int[] sprites;
	/** {@code connect=block}: extra ids that count as this block; null for none. */
	final boolean[] connectIds;
	final int[] cumulativeWeights;
	final int totalWeight;
	final int symmetry;
	final int width, height;

	CtmRule(int method, int faces, int metadata, int connect, boolean innerSeams, int[] sprites, boolean[] connectIds,
			int[] weights, int symmetry, int width, int height) {
		this.method = method;
		this.faces = faces;
		this.metadata = metadata;
		this.connect = connect;
		this.innerSeams = innerSeams;
		this.sprites = sprites;
		this.connectIds = connectIds;
		this.symmetry = symmetry;
		this.width = width;
		this.height = height;
		if (weights != null && weights.length == sprites.length) {
			int sum = 0;
			this.cumulativeWeights = new int[weights.length];
			for (int i = 0; i < weights.length; i++) {
				sum += Math.max(0, weights[i]);
				this.cumulativeWeights[i] = sum;
			}
			this.totalWeight = sum;
		} else {
			this.cumulativeWeights = null;
			this.totalWeight = 0;
		}
	}

	/**
	 * The sprite this rule gives the face, or -1 when it does not apply (wrong face or meta, or {@code top}
	 * with nothing above), so the next rule may.
	 */
	int apply(BlockView view, int x, int y, int z, int face, int base, int self, int selfMeta, boolean thin, double plane, int reach) {
		// selfMeta -1: the rule was found by the face's texture, not by this block, so its metadata says nothing here.
		if ((faces >> face & 1) == 0 || selfMeta >= 0 && (metadata >> selfMeta & 1) == 0) {
			return -1;
		}
		int tile;
		switch (method) {
			case CtmSpec.CTM: {
				int rx = RX[face], rz = RZ[face], ux = UX[face], uy = UY[face], uz = UZ[face];
				// A side the face does not reach (a stair step's inner edge) has its own border, whatever is next door.
				boolean l = (reach & REACH_LEFT) != 0 && conn(view, x - rx, y, z - rz, face, self, selfMeta, base, thin, plane);
				boolean r = (reach & REACH_RIGHT) != 0 && conn(view, x + rx, y, z + rz, face, self, selfMeta, base, thin, plane);
				boolean d = (reach & REACH_DOWN) != 0 && conn(view, x - ux, y - uy, z - uz, face, self, selfMeta, base, thin, plane);
				boolean u = (reach & REACH_UP) != 0 && conn(view, x + ux, y + uy, z + uz, face, self, selfMeta, base, thin, plane);
				int mask = (l ? CtmTable.LEFT : 0) | (r ? CtmTable.RIGHT : 0) | (d ? CtmTable.DOWN : 0) | (u ? CtmTable.UP : 0);
				if (u && l && conn(view, x + ux - rx, y + uy, z + uz - rz, face, self, selfMeta, base, thin, plane)) mask |= CtmTable.UP_LEFT;
				if (u && r && conn(view, x + ux + rx, y + uy, z + uz + rz, face, self, selfMeta, base, thin, plane)) mask |= CtmTable.UP_RIGHT;
				if (d && l && conn(view, x - ux - rx, y - uy, z - uz - rz, face, self, selfMeta, base, thin, plane)) mask |= CtmTable.DOWN_LEFT;
				if (d && r && conn(view, x - ux + rx, y - uy, z - uz + rz, face, self, selfMeta, base, thin, plane)) mask |= CtmTable.DOWN_RIGHT;
				tile = CtmTable.ctm(mask);
				break;
			}
			case CtmSpec.HORIZONTAL:
				if (face < 2) return -1;
				tile = horizontal(view, x, y, z, face, self, selfMeta, base, thin, plane, reach);
				break;
			case CtmSpec.VERTICAL:
				if (face < 2) return -1;
				tile = vertical(view, x, y, z, face, self, selfMeta, base, thin, plane, reach);
				break;
			case CtmSpec.HORIZONTAL_VERTICAL:
				if (face < 2) return -1;
				tile = horizontal(view, x, y, z, face, self, selfMeta, base, thin, plane, reach);
				if (tile == 3) {
					tile = vertical(view, x, y, z, face, self, selfMeta, base, thin, plane, reach);
					if (tile < 3) tile += 4;
				}
				break;
			case CtmSpec.VERTICAL_HORIZONTAL:
				if (face < 2) return -1;
				tile = vertical(view, x, y, z, face, self, selfMeta, base, thin, plane, reach);
				if (tile == 3) {
					tile = horizontal(view, x, y, z, face, self, selfMeta, base, thin, plane, reach);
					if (tile < 3) tile += 4;
				}
				break;
			case CtmSpec.TOP:
				if (face < 2 || (reach & REACH_UP) == 0 || !match(view, x, y + 1, z, face, self, selfMeta, base, plane)) return -1;
				tile = 0;
				break;
			case CtmSpec.RANDOM:
				tile = random(x, y, z, face);
				break;
			case CtmSpec.REPEAT:
				tile = repeat(x, y, z, face);
				break;
			case CtmSpec.FIXED:
				tile = 0;
				break;
			default:
				return -1;
		}
		int sprite = sprites[tile];
		return sprite < 0 ? base : sprite;
	}

	private int horizontal(BlockView view, int x, int y, int z, int face, int self, int selfMeta, int base, boolean thin, double plane, int reach) {
		int rx = RX[face], rz = RZ[face];
		return CtmTable.line((reach & REACH_LEFT) != 0 && conn(view, x - rx, y, z - rz, face, self, selfMeta, base, thin, plane),
			(reach & REACH_RIGHT) != 0 && conn(view, x + rx, y, z + rz, face, self, selfMeta, base, thin, plane));
	}

	private int vertical(BlockView view, int x, int y, int z, int face, int self, int selfMeta, int base, boolean thin, double plane, int reach) {
		return CtmTable.line((reach & REACH_DOWN) != 0 && conn(view, x, y - 1, z, face, self, selfMeta, base, thin, plane),
			(reach & REACH_UP) != 0 && conn(view, x, y + 1, z, face, self, selfMeta, base, thin, plane));
	}

	/** Which sides of the cell a face reaches, in the face's own frame: bits for left, right, down, up. */
	static final int REACH_LEFT = 1, REACH_RIGHT = 2, REACH_DOWN = 4, REACH_UP = 8, REACH_ALL = 15;

	/** The reach bits of the face of the block's current bounds. */
	static int reach(net.minecraft.block.Block block, int face) {
		return (reaches(block, -RX[face], 0, -RZ[face]) ? REACH_LEFT : 0) | (reaches(block, RX[face], 0, RZ[face]) ? REACH_RIGHT : 0)
			| (reaches(block, -UX[face], -UY[face], -UZ[face]) ? REACH_DOWN : 0) | (reaches(block, UX[face], UY[face], UZ[face]) ? REACH_UP : 0);
	}

	private static boolean reaches(net.minecraft.block.Block b, int dx, int dy, int dz) {
		if (dx != 0) return dx > 0 ? b.maxX >= 1.0 : b.minX <= 0.0;
		if (dy != 0) return dy > 0 ? b.maxY >= 1.0 : b.minY <= 0.0;
		return dz > 0 ? b.maxZ >= 1.0 : b.minZ <= 0.0;
	}

	/**
	 * A neighbour connects when it matches and (unless {@code innerSeams=true}) its own face on this side is not
	 * hidden by a matching block in front of it. Thin blocks (panes) have no "in front".
	 */
	private boolean conn(BlockView view, int x, int y, int z, int face, int self, int selfMeta, int base, boolean thin, double plane) {
		if (!match(view, x, y, z, face, self, selfMeta, base, plane)) return false;
		// The block in front shows us its opposite face (face ^ 1). A face inside its cell (a slab's top) has its
		// own cell in front of it, so nothing there can cover the neighbour's.
		return innerSeams || thin || plane != edge(face)
			|| !match(view, x + NX[face], y + NY[face], z + NZ[face], face ^ 1, self, selfMeta, base, edge(face ^ 1));
	}

	/**
	 * A neighbour matches by id (as the rule says), or by what it draws: its face on this side uses the same
	 * sprite and lies in the same plane as ours ({@code plane}: the face's coordinate within the cell along its
	 * axis, 1.0 for a full block's top, 0.5 for a bottom slab's). So a glass-clad stair's back joins a glass wall,
	 * a sandstone door the sandstone beside it, and a row of glass slabs one floor.
	 */
	private boolean match(BlockView view, int x, int y, int z, int face, int self, int selfMeta, int base, double plane) {
		if (y < 0 || y > 127) return false;
		int id = view.getBlockId(x, y, z);
		if (id <= 0 || id >= Block.BLOCKS.length) return false;
		if (plane == edge(face)) {
			if (id == self) {
				if (connect == CtmSpec.CONNECT_STATE) {
					if (view.getBlockMeta(x, y, z) == selfMeta) return true;
				} else if (connect != CtmSpec.CONNECT_TILE) {
					return true;
				}
			} else if (connect != CtmSpec.CONNECT_STATE && connect != CtmSpec.CONNECT_TILE && connectIds != null && id < connectIds.length && connectIds[id]) {
				return true;
			}
		}
		Block block = Block.BLOCKS[id];
		return block != null && block.getTextureId(view, x, y, z, face) == base && inPlane(block, view, x, y, z, face, plane);
	}

	/** The cell coordinate of a full block's face on this side: 1 for top, south and east, 0 for the others. */
	static double edge(int face) {
		return (face & 1) == 1 ? 1.0 : 0.0;
	}

	/**
	 * Whether a block's face on this side lies in {@code plane}. Full cubes are at the edge; anything else goes by
	 * its bounds at that position, unless it says where its faces are ({@link com.periut.retroapi.register.block.RetroBlockFaces}).
	 */
	static boolean inPlane(Block block, BlockView view, int x, int y, int z, int face, double plane) {
		if (block instanceof com.periut.retroapi.register.block.RetroBlockFaces faces) return faces.hasFace(view, x, y, z, face, plane);
		if (block.isFullCube()) return plane == edge(face);
		// The bounds are the block's shared state, and may belong to a face being drawn right now: put them back.
		double a = block.minX, b = block.minY, c = block.minZ, d = block.maxX, e = block.maxY, f = block.maxZ;
		block.updateBoundingBox(view, x, y, z);
		boolean same = Math.abs(planeOf(block, face) - plane) < 1.0E-4;
		block.minX = a; block.minY = b; block.minZ = c; block.maxX = d; block.maxY = e; block.maxZ = f;
		return same;
	}

	/** The cell coordinate of the face of the block's current bounds on this side. */
	static double planeOf(Block block, int face) {
		switch (face) {
			case 0: return block.minY;
			case 1: return block.maxY;
			case 2: return block.minZ;
			case 3: return block.maxZ;
			case 4: return block.minX;
			default: return block.maxX;
		}
	}

	private int random(int x, int y, int z, int face) {
		int f = symmetry == CtmSpec.SYMMETRY_ALL ? 0 : symmetry == CtmSpec.SYMMETRY_OPPOSITE ? face >> 1 : face;
		long h = x * 3129871L ^ z * 116129781L ^ y;
		h = h * h * 42317861L + h * 11L + f * 0x9E3779B97F4A7C15L;
		h ^= h >>> 29;
		h *= 0xBF58476D1CE4E5B9L;
		h ^= h >>> 32;
		int rand = (int) h & Integer.MAX_VALUE;
		if (cumulativeWeights == null || totalWeight <= 0) return rand % sprites.length;
		int pick = rand % totalWeight;
		for (int i = 0; i < cumulativeWeights.length; i++) {
			if (pick < cumulativeWeights[i]) return i;
		}
		return sprites.length - 1;
	}

	/** OptiFine 1.2.5 getConnectedTextureRepeat's per-face coordinates. */
	private int repeat(int x, int y, int z, int face) {
		int nx, ny;
		switch (face) {
			case 2 -> { nx = -x - 1; ny = -y; }
			case 3 -> { nx = x; ny = -y; }
			case 4 -> { nx = z; ny = -y; }
			case 5 -> { nx = -z - 1; ny = -y; }
			default -> { nx = x; ny = z; }
		}
		return Math.floorMod(ny, height) * width + Math.floorMod(nx, width);
	}
}
