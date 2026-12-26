package com.periut.retroapi.client.ctm;

import com.periut.retroapi.client.texture.AtlasExpander;
import com.periut.retroapi.register.block.RetroTexture;
import com.periut.retroapi.registry.event.IdRemapCallback;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.world.BlockView;

import java.util.List;

/**
 * Connected textures (CTM): data-driven, per-face sprite swaps in the OptiFine/Continuity {@code .properties}
 * format. See {@link CtmLoader} for where rules come from and {@link CtmSpec} for the keys.
 *
 * <p>How it costs nothing where unused: rules are flattened into one array per block id, each holding a rule
 * chain per (meta, face), and one array per sprite index for {@code matchTiles}. A face of a block with no rule
 * is one array read. A face with a rule reads its four edge neighbours (and a corner only where both edges
 * beside it connect), looks the result up in {@link CtmTable}, and returns a sprite index; nothing allocates.
 *
 * <p>The vanilla block renderer asks {@link #sprite} for every face it draws ({@code CtmFaceMixin}), so every
 * renderer built on it gets the swap, RetroDragon's threaded mesher included: the rules are immutable once
 * built and read only the {@code BlockView} they are handed. Renderers that draw their own quads (panes) call
 * {@link #sprite} themselves.
 *
 * <p>Not under StationAPI, whose atlas and renderer are its own.
 */
@Environment(EnvType.CLIENT)
public final class RetroCtm {
	private RetroCtm() {}

	static final String MOD_ID = "retroapi";

	/** False under StationAPI. */
	public static final boolean SUPPORTED = !FabricLoader.getInstance().isModLoaded("stationapi");

	private static volatile boolean enabled = SUPPORTED;
	private static volatile List<Entry> entries = List.of();
	private static volatile Baked baked;

	private static final Baked EMPTY = new Baked(new CtmRule[0][][], null);

	static {
		// Rules hold blocks, not ids; an id move only means the flat arrays are rebuilt.
		IdRemapCallback.EVENT.register(remap -> baked = null);
	}

	/** A resolved properties file: what {@link CtmLoader} hands over, baked into arrays on first use. */
	record Entry(CtmSpec spec, Block[] blocks, int[] blockMetas, RetroTexture[] matchTiles, Block[] connectBlocks,
			RetroTexture[] tiles) {}

	private record Baked(CtmRule[][][] byBlock, CtmRule[][] byTile) {}

	/**
	 * Whether connected textures are drawn (the "Connected Textures" option). Never while a mod's own sheet is bound:
	 * the rules go by tile numbers of the terrain atlas, which are other pictures there.
	 */
	public static boolean isEnabled() {
		return enabled && !AtlasExpander.onSheet();
	}

	/**
	 * Turns connected textures on or off, and re-meshes the world when that changes. Client thread.
	 */
	public static void setEnabled(boolean on) {
		on &= SUPPORTED;
		if (enabled == on) return;
		enabled = on;
		Object game = FabricLoader.getInstance().getGameInstance();
		if (game instanceof Minecraft minecraft && minecraft.world != null && minecraft.worldRenderer != null) {
			minecraft.worldRenderer.reload();
		}
	}

	static void setEntries(List<Entry> list) {
		entries = List.copyOf(list);
		baked = null;
	}

	/**
	 * The sprite to draw a block face with: the connected tile if a rule covers this block (or this sprite) on
	 * this face, else {@code base}. Thread-safe, allocation-free; reads only {@code view}.
	 *
	 * @param face vanilla face index: 0 bottom, 1 top, 2 north (-Z), 3 south (+Z), 4 west (-X), 5 east (+X)
	 * @param base the sprite the face would have without connected textures
	 * @param thin true for a thin plane (a pane): neighbours connect without the "is its face covered" test
	 */
	public static int sprite(BlockView view, Block block, int x, int y, int z, int face, int base, boolean thin) {
		return sprite(view, block, x, y, z, face, base, thin, CtmRule.edge(face));
	}

	/**
	 * {@link #sprite} for a face that may lie inside its cell: {@code plane} is its coordinate along its axis
	 * (a bottom slab's top is 0.5). It joins neighbours whose face on this side is in the same plane.
	 */
	public static int sprite(BlockView view, Block block, int x, int y, int z, int face, int base, boolean thin, double plane) {
		return sprite(view, block, x, y, z, face, base, thin, plane, CtmRule.REACH_ALL);
	}

	/**
	 * {@link #sprite} for a face that may not reach every side of its cell ({@code reach}, from {@link #reach}): a
	 * side it stops short of keeps its border instead of joining whatever is next door.
	 */
	public static int sprite(BlockView view, Block block, int x, int y, int z, int face, int base, boolean thin, double plane, int reach) {
		if (!isEnabled() || view == null || block == null) return base;
		Baked b = baked;
		if (b == null) b = bake();
		int id = block.id;
		int meta = -1;
		CtmRule[] chain = null;
		CtmRule[][][] byBlock = b.byBlock;
		if (id >= 0 && id < byBlock.length) {
			CtmRule[][] slots = byBlock[id];
			if (slots != null) {
				meta = view.getBlockMeta(x, y, z) & 15;
				chain = slots[meta * 6 + face];
			}
		}
		if (chain == null) {
			// Found by the sprite the face is drawn with (a clad block wearing glass): this block is not the
			// rule's, so neither its id nor its metadata take part; neighbours match by texture.
			CtmRule[][] byTile = b.byTile;
			if (byTile == null || base < 0 || base >= byTile.length || (chain = byTile[base]) == null) return base;
			id = -1;
			meta = -1;
		}
		for (int i = 0; i < chain.length; i++) {
			int s = chain[i].apply(view, x, y, z, face, base, id, meta, thin, plane, reach);
			if (s >= 0) return s;
		}
		return base;
	}

	/** {@link #sprite} for an ordinary full face. */
	public static int sprite(BlockView view, Block block, int x, int y, int z, int face, int base) {
		return sprite(view, block, x, y, z, face, base, false);
	}

	private static synchronized Baked bake() {
		Baked b = baked;
		if (b != null) return b;
		List<Entry> list = entries;
		if (list.isEmpty()) {
			baked = EMPTY;
			return EMPTY;
		}
		int ids = Block.BLOCKS.length;
		CtmRule[][][] byBlock = new CtmRule[ids][][];
		CtmRule[][] byTile = null;
		for (Entry e : list) {
			CtmSpec spec = e.spec();
			int[] sprites = new int[e.tiles().length];
			for (int i = 0; i < sprites.length; i++) sprites[i] = e.tiles()[i] == null ? -1 : e.tiles()[i].id;
			boolean[] connectIds = null;
			if (e.connectBlocks().length > 0) {
				connectIds = new boolean[ids];
				for (Block c : e.connectBlocks()) if (c.id >= 0 && c.id < ids) connectIds[c.id] = true;
			}
			CtmRule rule = new CtmRule(spec.method, spec.faces, spec.metadata, spec.connect, spec.innerSeams, sprites,
				connectIds, spec.weights, spec.symmetry, spec.width, spec.height);
			for (int k = 0; k < e.blocks().length; k++) {
				int id = e.blocks()[k].id;
				if (id < 0 || id >= ids || Block.BLOCKS[id] != e.blocks()[k]) continue;
				int metas = spec.metadata & e.blockMetas()[k];
				CtmRule[][] slots = byBlock[id];
				if (slots == null) byBlock[id] = slots = new CtmRule[16 * 6][];
				for (int meta = 0; meta < 16; meta++) {
					if ((metas >> meta & 1) == 0) continue;
					for (int face = 0; face < 6; face++) {
						if ((spec.faces >> face & 1) != 0) slots[meta * 6 + face] = prepend(rule, slots[meta * 6 + face]);
					}
				}
			}
			// The matched blocks' own sprites go in the by-texture index too, so any face drawn with them (a
			// clad block wearing one) finds the rule.
			java.util.Set<Integer> tiles = new java.util.LinkedHashSet<>();
			for (RetroTexture tile : e.matchTiles()) tiles.add(tile.id);
			for (int k = 0; k < e.blocks().length; k++) {
				Block block = e.blocks()[k];
				int metas = spec.metadata & e.blockMetas()[k];
				for (int meta = 0; meta < 16; meta++) {
					if ((metas >> meta & 1) == 0) continue;
					for (int face = 0; face < 6; face++) {
						if ((spec.faces >> face & 1) != 0) tiles.add(block.getTexture(face, meta));
					}
				}
			}
			for (int s : tiles) {
				if (s < 0 || s > 65535) continue;
				if (byTile == null || s >= byTile.length) {
					CtmRule[][] grown = new CtmRule[Math.max(s + 1, byTile == null ? 1024 : byTile.length * 2)][];
					if (byTile != null) System.arraycopy(byTile, 0, grown, 0, byTile.length);
					byTile = grown;
				}
				byTile[s] = prepend(rule, byTile[s]);
			}
		}
		b = new Baked(byBlock, byTile);
		baked = b;
		return b;
	}

	/** Which sides of its cell the face of the block's current (render) bounds reaches, for {@link #sprite}. */
	public static int reach(Block block, int face) {
		return CtmRule.reach(block, face);
	}

	/** The cell coordinate of the face of the block's current (render) bounds on this side. */
	public static double planeOf(Block block, int face) {
		return CtmRule.planeOf(block, face);
	}

	/**
	 * {@link #sprite} for a block standing in a column of {@code height} copies of itself with nothing else
	 * around: for an icon drawn in parts, such as a door's two halves. {@code index} 0 is the bottom.
	 */
	public static int columnSprite(Block block, int meta, int face, int base, int height, int index) {
		if (!isEnabled() || block == null) return base;
		return sprite(new ColumnView(block.id, meta, height), block, 0, ColumnView.BASE_Y + index, 0, face, base);
	}

	private record ColumnView(int id, int meta, int height) implements BlockView {
		static final int BASE_Y = 64;

		private boolean in(int x, int y, int z) {
			return x == 0 && z == 0 && y >= BASE_Y && y < BASE_Y + height;
		}

		@Override public int getBlockId(int x, int y, int z) { return in(x, y, z) ? id : 0; }
		@Override public int getBlockMeta(int x, int y, int z) { return in(x, y, z) ? meta : 0; }
		@Override public net.minecraft.block.entity.BlockEntity getBlockEntity(int x, int y, int z) { return null; }
		@Override public float getNaturalBrightness(int x, int y, int z, int blockLight) { return 1.0F; }
		@Override public float getLuminance(int x, int y, int z) { return 1.0F; }
		@Override public net.minecraft.block.material.Material getMaterial(int x, int y, int z) {
			return in(x, y, z) ? Block.BLOCKS[id].material : net.minecraft.block.material.Material.AIR;
		}
		@Override public boolean isOpaque(int x, int y, int z) { return false; }
		@Override public boolean shouldSuffocate(int x, int y, int z) { return false; }
		@Override public net.minecraft.world.biome.source.BiomeSource getBiomeSource() { return null; }
	}

	/** Later files win: their rule goes first in the chain. */
	private static CtmRule[] prepend(CtmRule rule, CtmRule[] chain) {
		if (chain == null) return new CtmRule[]{rule};
		CtmRule[] out = new CtmRule[chain.length + 1];
		out[0] = rule;
		System.arraycopy(chain, 0, out, 1, chain.length);
		return out;
	}
}
