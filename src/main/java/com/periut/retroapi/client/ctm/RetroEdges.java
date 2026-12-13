package com.periut.retroapi.client.ctm;

import com.periut.retroapi.register.block.RetroTexture;
import com.periut.retroapi.registry.event.IdRemapCallback;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;

import java.util.List;

/**
 * Texture edges: a texture with a frame (glass's outline, sandstone's top band, a bookshelf's sides) keeps it
 * where a face is cut short of the texture's edge, such as a slab's side or a door's edge. The face is drawn in up
 * to nine pieces: along each cut edge a strip N pixels wide takes the texture's own edge pixels, and the middle
 * keeps its ordinary mapping. N per texture edge comes from data files.
 *
 * <p>Files: {@code assets/<ns>/retroapi/edges/*.properties}, in mods or the texture pack, found next to the
 * connected-texture rules ({@link CtmLoader}) and switched with them. Keys:
 * <pre>
 * matchBlocks=glass        # or matchTiles=sprite names; faces= and metadata= as for connected textures
 * top=1                    # pixels pulled in from the texture's top edge (rows 0..n)
 * bottom=1  left=1  right=1
 * all=1                    # the four at once (a side named on its own wins)
 * </pre>
 * Edges are in the texture's own space, as the image is drawn. They are keyed by the face's sprite before
 * connected textures, and copied from the sprite actually drawn, so a connected glass tile only frames its
 * unconnected sides.
 */
@Environment(EnvType.CLIENT)
public final class RetroEdges {
	private RetroEdges() {}

	record Entry(Block[] blocks, int[] blockMetas, int metadata, int faces, RetroTexture[] tiles, int packed) {}

	private static final ThreadLocal<double[][]> SIBLINGS = new ThreadLocal<>();

	/**
	 * For a renderer drawing one block as several faces: the faces it draws, each {@code {face, minX, minY, minZ,
	 * maxX, maxY, maxZ}} in cell coordinates (null entries skipped), until {@link #clearSiblings}. Where a face is cut
	 * short but another of these continues it in the same plane (a stair side's slab part under its step), no edge
	 * strip is drawn along that stretch. Per thread.
	 */
	public static void setSiblings(double[][] faces) {
		SIBLINGS.set(faces);
	}

	public static void clearSiblings() {
		SIBLINGS.remove();
	}

	/** The faces set by {@link #setSiblings}, or null. */
	public static double[][] siblings() {
		return SIBLINGS.get();
	}

	private static volatile List<Entry> entries = List.of();
	private static volatile int[] baked;

	static {
		IdRemapCallback.EVENT.register(remap -> baked = null);
	}

	static void setEntries(List<Entry> list) {
		entries = List.copyOf(list);
		baked = null;
	}

	/** Packs the four edge widths (0..16 pixels each). */
	static int pack(int top, int bottom, int left, int right) {
		return clamp(top) | clamp(bottom) << 8 | clamp(left) << 16 | clamp(right) << 24;
	}

	private static int clamp(int n) {
		return Math.max(0, Math.min(16, n));
	}

	public static int top(int packed) { return packed & 0xFF; }
	public static int bottom(int packed) { return packed >> 8 & 0xFF; }
	public static int left(int packed) { return packed >> 16 & 0xFF; }
	public static int right(int packed) { return packed >>> 24; }

	/** The packed edge widths for a sprite, 0 for none (or with connected textures off). Thread-safe. */
	public static int of(int sprite) {
		if (!RetroCtm.isEnabled() || sprite < 0) return 0;
		int[] b = baked;
		if (b == null) b = bake();
		return sprite < b.length ? b[sprite] : 0;
	}

	private static synchronized int[] bake() {
		int[] b = baked;
		if (b != null) return b;
		int[] out = new int[0];
		for (Entry e : entries) {
			java.util.Set<Integer> sprites = new java.util.LinkedHashSet<>();
			for (RetroTexture t : e.tiles()) sprites.add(t.id);
			for (int k = 0; k < e.blocks().length; k++) {
				int metas = e.metadata() & e.blockMetas()[k];
				for (int meta = 0; meta < 16; meta++) {
					if ((metas >> meta & 1) == 0) continue;
					for (int face = 0; face < 6; face++) {
						if ((e.faces() >> face & 1) != 0) sprites.add(e.blocks()[k].getTexture(face, meta));
					}
				}
			}
			for (int s : sprites) {
				if (s < 0 || s > 65535) continue;
				if (s >= out.length) out = java.util.Arrays.copyOf(out, Math.max(s + 1, Math.max(1024, out.length * 2)));
				out[s] = e.packed();   // later files win
			}
		}
		baked = out;
		return out;
	}
}
