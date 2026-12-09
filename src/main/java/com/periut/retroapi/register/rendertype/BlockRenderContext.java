package com.periut.retroapi.register.rendertype;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.world.BlockView;
import com.periut.retroapi.client.model.RetroAtlas;
import com.periut.retroapi.client.render.RetroBlockColors;
import com.periut.retroapi.state.RetroBlockState;
import com.periut.retroapi.state.RetroStates;

/**
 * Context passed to {@link CustomBlockRenderer} implementations.
 * Provides access to the block, position, world, and rendering helpers.
 * Not annotated @Environment(CLIENT) so that lambdas referencing this type
 * can be created on the server without triggering class-loading errors.
 */
public class BlockRenderContext {

	private static final float[] FACE_SHADES = {0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F};

	// [face][3] - normal direction offset
	private static final int[][] FACE_NORMALS = {
		{0, -1, 0}, // bottom
		{0, +1, 0}, // top
		{0, 0, -1}, // north
		{0, 0, +1}, // south
		{-1, 0, 0}, // west
		{+1, 0, 0}, // east
	};

	// [face][vertex][edge_index][3] - two tangent edge offsets per vertex for AO sampling.
	// The FIRST edge is the one vanilla falls back on for the corner sample when both edges are opaque.
	// Vertex order matches the vanilla face rendering winding.
	private static final int[][][][] FACE_AO_EDGES = {
		// Bottom (face 0): V1=SW, V2=NW, V3=NE, V4=SE
		{{{-1, 0, 0}, {0, 0, +1}}, {{-1, 0, 0}, {0, 0, -1}}, {{+1, 0, 0}, {0, 0, -1}}, {{+1, 0, 0}, {0, 0, +1}}},
		// Top (face 1): V1=SE, V2=NE, V3=NW, V4=SW
		{{{+1, 0, 0}, {0, 0, +1}}, {{+1, 0, 0}, {0, 0, -1}}, {{-1, 0, 0}, {0, 0, -1}}, {{-1, 0, 0}, {0, 0, +1}}},
		// North (face 2): V1=WestTop, V2=EastTop, V3=EastBot, V4=WestBot
		{{{-1, 0, 0}, {0, +1, 0}}, {{+1, 0, 0}, {0, +1, 0}}, {{+1, 0, 0}, {0, -1, 0}}, {{-1, 0, 0}, {0, -1, 0}}},
		// South (face 3): V1=WestTop, V2=WestBot, V3=EastBot, V4=EastTop
		{{{-1, 0, 0}, {0, +1, 0}}, {{-1, 0, 0}, {0, -1, 0}}, {{+1, 0, 0}, {0, -1, 0}}, {{+1, 0, 0}, {0, +1, 0}}},
		// West (face 4): V1=TopSouth, V2=TopNorth, V3=BotNorth, V4=BotSouth
		{{{0, 0, +1}, {0, +1, 0}}, {{0, 0, -1}, {0, +1, 0}}, {{0, 0, -1}, {0, -1, 0}}, {{0, 0, +1}, {0, -1, 0}}},
		// East (face 5): V1=BotSouth, V2=BotNorth, V3=TopNorth, V4=TopSouth
		{{{0, 0, +1}, {0, -1, 0}}, {{0, 0, -1}, {0, -1, 0}}, {{0, 0, -1}, {0, +1, 0}}, {{0, 0, +1}, {0, +1, 0}}},
	};

	private final BlockRenderManager blockRenderer;
	private final Block block;
	private final int x, y, z;
	private final BlockView world;

	public BlockRenderContext(BlockRenderManager blockRenderer, Block block, int x, int y, int z, BlockView world) {
		this.blockRenderer = blockRenderer;
		this.block = block;
		this.x = x;
		this.y = y;
		this.z = z;
		this.world = world;
	}

	public Block getBlock() { return block; }
	public int getX() { return x; }
	public int getY() { return y; }
	public int getZ() { return z; }
	public BlockView getWorld() { return world; }
	public BlockRenderManager getBlockRenderer() { return blockRenderer; }

	/** Get the Tesselator instance for direct vertex submission. */
	public Tessellator tesselator() { return Tessellator.INSTANCE; }

	/** Get block metadata at this position. */
	public int getMetadata() { return world.getBlockMeta(x, y, z); }

	/**
	 * Get the flattened block state at this position. Blocks with no declared properties
	 * get the implicit {@code meta} property, so this never returns null for a valid block.
	 */
	public RetroBlockState getState() {
		RetroBlockState state = RetroStates.get(world, x, y, z);
		return state != null ? state : RetroStates.getDefault(block);
	}

	/** Get brightness at this block's position. */
	public float getBrightness() { return block.getLuminance(world, x, y, z); }

	/** Get brightness at an arbitrary position. */
	public float getBrightness(int bx, int by, int bz) {
		return block.getLuminance(world, bx, by, bz);
	}

	/**
	 * Get the sprite index for a specific face.
	 * Face indices: 0=bottom, 1=top, 2=north, 3=south, 4=west, 5=east.
	 */
	public int getSprite(int face) { return block.getTextureId(world, x, y, z, face); }

	/**
	 * Check if a face should be rendered (accounts for neighbor occlusion).
	 * Face indices: 0=bottom, 1=top, 2=north, 3=south, 4=west, 5=east.
	 */
	public boolean shouldRenderFace(int face) {
		int nx = x, ny = y, nz = z;
		switch (face) {
			case 0: ny--; break;
			case 1: ny++; break;
			case 2: nz--; break;
			case 3: nz++; break;
			case 4: nx--; break;
			case 5: nx++; break;
		}
		return block.isSideVisible(world, nx, ny, nz, face);
	}

	/** Render this block as a standard full cube with vanilla lighting (flat or smooth). */
	public boolean renderFullCube() {
		return blockRenderer.renderBlock(block, x, y, z);
	}

	// === Lit face rendering ===

	/** True when the player has smooth lighting (ambient occlusion) enabled. */
	public static boolean isSmoothLighting() {
		// Called directly: a getMethod("isAmbientOcclusionEnabled") probe only matched the dev-time name, so release
		// jars (intermediary names) never found it and every custom renderer was flat-lit.
		return Minecraft.isAmbientOcclusionEnabled();
	}

	/**
	 * Render a face with automatic lighting.
	 * Uses smooth lighting (ambient occlusion) when enabled in settings,
	 * otherwise uses flat per-face lighting.
	 * <p>
	 * The face is drawn at the block's CURRENT bounds ({@code block.setBoundingBox}), and is lit the
	 * way beta lights a block with those bounds (a slab, a stair step, a fence rail):
	 * <ul>
	 * <li><b>Flat:</b> a face lying on the edge of the block cell takes the brightness of the
	 *     neighbouring cell; a face inset inside the cell takes the block's own cell.</li>
	 * <li><b>Smooth:</b> the four corners are sampled from the neighbouring cell layer, on the edge or
	 *     not. That is what b1.7.3 does (it has no rule for inset faces, which is why a vanilla slab's
	 *     top goes dark under a ceiling), so a custom block matches the vanilla one beside it. Call
	 *     {@link #insetFacesUseOwnCell(boolean)} for the corrected sampling instead.</li>
	 * </ul>
	 * One deliberate difference: an inset BOTTOM face is lit from the block's own cell in both modes.
	 * Beta always reads the cell below, which paints the underside of anything hovering over a floor
	 * black; none of its own shapes show one except the fence rail.
	 * <p>
	 * Face indices: 0=bottom, 1=top, 2=north, 3=south, 4=west, 5=east.
	 */
	public void renderLitFace(int face, int sprite) {
		renderLitFace(face, sprite, 1.0F, 1.0F, 1.0F);
	}

	/**
	 * {@link #renderLitFace(int, int)} for one part of a multi-box shape: points the block's bounds at
	 * the part ({@code 0..1} block-local coordinates), draws the face, and puts the bounds back.
	 *
	 * <pre>
	 * // the top of a bottom slab: inset, so flat lighting reads the block's own cell
	 * ctx.renderLitFace(1, sprite, 0, 0, 0, 1, 0.5, 1);
	 * </pre>
	 */
	public void renderLitFace(int face, int sprite,
			double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		renderLitFace(face, sprite, minX, minY, minZ, maxX, maxY, maxZ, null, 0);
	}

	/**
	 * {@link #renderLitFace(int, int)} wearing another block's colour: for a block drawn in a
	 * <em>material</em>'s sprites (a camouflaged, clad or framed block), tinted the way vanilla tints
	 * that material.
	 * <ul>
	 * <li>The face is multiplied by the material's colour multiplier at this position (biome grass and
	 *     foliage colour, spruce and birch leaves by {@code materialMeta}); a material that leaves
	 *     that white but has a {@link com.periut.retroapi.client.render.RetroBlockColors} provider
	 *     takes the provider's colour (tint index 0).</li>
	 * <li>A grass-like material ({@code textureId == 3}) is tinted on top only, as vanilla does, and
	 *     with fancy graphics its side sprite gets the tinted grass edge overlay drawn over it.</li>
	 * </ul>
	 *
	 * @param sprite       the sprite to draw, normally {@code material.getTexture(face, materialMeta)}
	 * @param material     the block whose look is being worn, or null for no tint
	 * @param materialMeta that block's metadata
	 */
	public void renderLitFace(int face, int sprite, Block material, int materialMeta) {
		if (material == null) {
			renderLitFace(face, sprite, 1.0F, 1.0F, 1.0F);
			return;
		}
		int color = materialColor(material, materialMeta);
		float r = (color >> 16 & 0xFF) / 255.0F;
		float g = (color >> 8 & 0xFF) / 255.0F;
		float b = (color & 0xFF) / 255.0F;
		if (GameRenderer.anaglyph3d) {
			float ar = (r * 30.0F + g * 59.0F + b * 11.0F) / 100.0F;
			float ag = (r * 30.0F + g * 70.0F) / 100.0F;
			float ab = (r * 30.0F + b * 70.0F) / 100.0F;
			r = ar;
			g = ag;
			b = ab;
		}
		// Vanilla's own test for "grass": only the top is tinted, the sides get the overlay.
		boolean grassLike = material.textureId == 3;
		if (grassLike && face != 1) {
			renderLitFace(face, sprite, 1.0F, 1.0F, 1.0F);
			if (face >= 2 && sprite == 3 && BlockRenderManager.fancyGraphics
					&& ((RetroBlockRendererAccess) blockRenderer).retroapi$getTextureOverride() < 0) {
				renderLitFace(face, 38, r, g, b);
			}
		} else {
			renderLitFace(face, sprite, r, g, b);
		}
	}

	/**
	 * The part-bounds and material forms together: one face of one box of a multi-box shape, lit like a
	 * vanilla partial block and tinted like the material it wears. See
	 * {@link #renderLitFace(int, int, double, double, double, double, double, double)} and
	 * {@link #renderLitFace(int, int, Block, int)}.
	 */
	public void renderLitFace(int face, int sprite,
			double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
			Block material, int materialMeta) {
		double oldMinX = block.minX, oldMinY = block.minY, oldMinZ = block.minZ;
		double oldMaxX = block.maxX, oldMaxY = block.maxY, oldMaxZ = block.maxZ;
		block.minX = minX;
		block.minY = minY;
		block.minZ = minZ;
		block.maxX = maxX;
		block.maxY = maxY;
		block.maxZ = maxZ;
		renderLitFace(face, sprite, material, materialMeta);
		block.minX = oldMinX;
		block.minY = oldMinY;
		block.minZ = oldMinZ;
		block.maxX = oldMaxX;
		block.maxY = oldMaxY;
		block.maxZ = oldMaxZ;
	}

	/**
	 * Chooses where smooth lighting samples a face that is inset inside the block cell.
	 * <p>
	 * {@code false} (the default) is b1.7.3: always the neighbouring cell layer, so the top of a
	 * slab-shaped part goes dark under a ceiling exactly as a vanilla slab's does. {@code true} samples
	 * the block's own cell layer for inset faces, which is how later versions of the game fixed it;
	 * the block then no longer matches a vanilla slab or stair standing next to it. Flat lighting and
	 * faces on the edge of the cell are the same either way.
	 */
	public void insetFacesUseOwnCell(boolean ownCell) {
		this.insetOwnCell = ownCell;
	}

	/**
	 * The colour vanilla would multiply a block's faces by if {@code material} (with
	 * {@code materialMeta}) stood at this position, as 0xRRGGBB: its colour multiplier, or its
	 * {@link com.periut.retroapi.client.render.RetroBlockColors} provider when it has one and leaves
	 * the multiplier white.
	 */
	public int materialColor(Block material, int materialMeta) {
		if (material == tintMaterial && materialMeta == tintMeta) {
			return tintColor;
		}
		if (materialView == null) {
			materialView = new MaterialView();
		}
		materialView.set(world, x, y, z, material.id, materialMeta);
		int color = material.getColorMultiplier(materialView, x, y, z);
		if (color == 0xFFFFFF) {
			RetroBlockColors.Provider provider = RetroBlockColors.get(material);
			if (provider != null) {
				color = provider.getColor(RetroStates.fromIndex(material, materialMeta), world, x, y, z, 0);
			}
		}
		tintMaterial = material;
		tintMeta = materialMeta;
		tintColor = color;
		return color;
	}

	private boolean insetOwnCell;
	private Block tintMaterial;
	private int tintMeta;
	private int tintColor;
	private MaterialView materialView;

	/**
	 * The world, except that this one position holds the material. A colour multiplier asks the world
	 * what stands at its position (leaves read their species from the metadata there), and what stands
	 * there is the block doing the drawing.
	 */
	private static final class MaterialView implements BlockView {
		private BlockView world;
		private int x, y, z, id, meta;

		void set(BlockView world, int x, int y, int z, int id, int meta) {
			this.world = world;
			this.x = x;
			this.y = y;
			this.z = z;
			this.id = id;
			this.meta = meta;
		}

		private boolean here(int bx, int by, int bz) {
			return bx == x && by == y && bz == z;
		}

		@Override public int getBlockId(int bx, int by, int bz) { return here(bx, by, bz) ? id : world.getBlockId(bx, by, bz); }
		@Override public int getBlockMeta(int bx, int by, int bz) { return here(bx, by, bz) ? meta : world.getBlockMeta(bx, by, bz); }
		@Override public net.minecraft.block.entity.BlockEntity getBlockEntity(int bx, int by, int bz) { return here(bx, by, bz) ? null : world.getBlockEntity(bx, by, bz); }
		@Override public float getNaturalBrightness(int bx, int by, int bz, int blockLight) { return world.getNaturalBrightness(bx, by, bz, blockLight); }
		@Override public float getLuminance(int bx, int by, int bz) { return world.getLuminance(bx, by, bz); }
		@Override public net.minecraft.block.material.Material getMaterial(int bx, int by, int bz) { return here(bx, by, bz) ? Block.BLOCKS[id].material : world.getMaterial(bx, by, bz); }
		@Override public boolean isOpaque(int bx, int by, int bz) { return world.isOpaque(bx, by, bz); }
		@Override public boolean shouldSuffocate(int bx, int by, int bz) { return world.shouldSuffocate(bx, by, bz); }
		@Override public net.minecraft.world.biome.source.BiomeSource getBiomeSource() { return world.getBiomeSource(); }
	}

	private void renderLitFace(int face, int sprite, float r, float g, float b) {
		if (isSmoothLighting()) {
			renderSmoothFace(face, sprite, r, g, b);
		} else {
			renderFlatFace(face, sprite, r, g, b);
		}
	}

	/** True when a face of the block's current bounds lies inside the cell rather than on its edge. */
	private boolean isInset(int face) {
		switch (face) {
			case 0: return block.minY > 0.0;
			case 1: return block.maxY < 1.0;
			case 2: return block.minZ > 0.0;
			case 3: return block.maxZ < 1.0;
			case 4: return block.minX > 0.0;
			default: return block.maxX < 1.0;
		}
	}

	/**
	 * Render all 6 faces with automatic lighting, using the block's sprites.
	 * Only renders faces that pass the visibility check.
	 */
	public void renderAllLitFaces() {
		for (int face = 0; face < 6; face++) {
			if (shouldRenderFace(face)) {
				renderLitFace(face, getSprite(face));
			}
		}
	}

	/**
	 * Render all 6 faces with automatic lighting using a single sprite.
	 * Only renders faces that pass the visibility check.
	 */
	public void renderAllLitFaces(int sprite) {
		for (int face = 0; face < 6; face++) {
			if (shouldRenderFace(face)) {
				renderLitFace(face, sprite);
			}
		}
	}

	private void renderFlatFace(int face, int sprite, float r, float g, float b) {
		float shade = FACE_SHADES[face];
		int[] n = FACE_NORMALS[face];
		// BlockRenderManager.renderFlat: the neighbour for a face on the edge of the cell, the block's
		// own cell for an inset one.
		float brightness = isInset(face)
			? block.getLuminance(world, x, y, z)
			: block.getLuminance(world, x + n[0], y + n[1], z + n[2]);

		Tessellator.INSTANCE.color(shade * brightness * r, shade * brightness * g, shade * brightness * b);
		renderFace(face, sprite);
	}

	private void renderSmoothFace(int face, int sprite, float r, float g, float b) {
		float shade = FACE_SHADES[face];
		int[] n = FACE_NORMALS[face];

		// BlockRenderManager.renderSmooth samples the neighbour layer whatever the bounds are. An inset
		// face moves to the block's own layer only for the bottom, or when the renderer asked for it.
		boolean ownLayer = (face == 0 || insetOwnCell) && isInset(face);
		int cx = x, cy = y, cz = z;
		if (!ownLayer) {
			cx += n[0];
			cy += n[1];
			cz += n[2];
		}
		float centerB = block.getLuminance(world, cx, cy, cz);

		// Compute per-vertex brightness using AO sampling
		float[] vb = smoothScratch;
		int[][][] faceEdges = FACE_AO_EDGES[face];
		for (int v = 0; v < 4; v++) {
			int[] e1 = faceEdges[v][0];
			int[] e2 = faceEdges[v][1];

			float edge1B = block.getLuminance(world, cx + e1[0], cy + e1[1], cz + e1[2]);
			float edge2B = block.getLuminance(world, cx + e2[0], cy + e2[1], cz + e2[2]);

			// Check edge translucency for AO occlusion
			boolean e1Trans = Block.BLOCKS_ALLOW_VISION[world.getBlockId(cx + e1[0], cy + e1[1], cz + e1[2])];
			boolean e2Trans = Block.BLOCKS_ALLOW_VISION[world.getBlockId(cx + e2[0], cy + e2[1], cz + e2[2])];

			float cornerB;
			if (!e1Trans && !e2Trans) {
				// Both edges opaque: corner is occluded (AO shadow)
				cornerB = edge1B;
			} else {
				cornerB = block.getLuminance(world,
					cx + e1[0] + e2[0], cy + e1[1] + e2[1], cz + e1[2] + e2[2]);
			}

			vb[v] = (centerB + edge1B + edge2B + cornerB) / 4.0F;
		}

		// Set per-vertex colors on the BlockRenderer and render
		RetroBlockRendererAccess access = (RetroBlockRendererAccess) blockRenderer;
		access.retroapi$setupSmoothFace(vb[0], vb[1], vb[2], vb[3], shade * r, shade * g, shade * b);
		renderFace(face, sprite);
		access.retroapi$cleanupSmoothFace();
	}

	private final float[] smoothScratch = new float[4];

	// === Raw face rendering (no lighting) ===

	/**
	 * Render a single face by index (no lighting applied).
	 * Face indices: 0=bottom, 1=top, 2=north, 3=south, 4=west, 5=east.
	 */
	public void renderFace(int face, int sprite) {
		switch (face) {
			case 0: blockRenderer.renderBottomFace(block, x, y, z, sprite); break;
			case 1: blockRenderer.renderTopFace(block, x, y, z, sprite); break;
			case 2: blockRenderer.renderEastFace(block, x, y, z, sprite); break;
			case 3: blockRenderer.renderWestFace(block, x, y, z, sprite); break;
			case 4: blockRenderer.renderNorthFace(block, x, y, z, sprite); break;
			case 5: blockRenderer.renderSouthFace(block, x, y, z, sprite); break;
		}
	}

	// === Texture control: sprite override, flip, rotation, sub-rectangles =========================
	// The primitives a connected-texture / trim / decal renderer needs.

	/**
	 * Forces every face drawn from here on to use one sprite, whatever the block says. Pair with
	 * {@link #clearSpriteOverride()} (or pass -1) - it is renderer state, not per-call.
	 */
	public void spriteOverride(int sprite) {
		((RetroBlockRendererAccess) blockRenderer).retroapi$setTextureOverride(sprite);
	}

	/** Drops a {@link #spriteOverride(int)} and goes back to the block's own textures. */
	public void clearSpriteOverride() {
		((RetroBlockRendererAccess) blockRenderer).retroapi$setTextureOverride(-1);
	}

	/**
	 * Mirrors the texture horizontally on the faces drawn from here on (no mirrored sprite copies
	 * needed). Renderer state: remember to switch it back off.
	 */
	public void flipTexture(boolean flipped) {
		((RetroBlockRendererAccess) blockRenderer).retroapi$setFlipTexture(flipped);
	}

	/**
	 * Rotates a face's texture in 90° steps (0-3), the way vanilla varies grass and sand. Face indices are
	 * the usual 0 bottom, 1 top, 2 north, 3 south, 4 west, 5 east.
	 */
	public void faceRotation(int face, int quarterTurns) {
		((RetroBlockRendererAccess) blockRenderer).retroapi$setFaceRotation(face, quarterTurns);
	}

	/** Clears every per-face rotation set by {@link #faceRotation}. */
	public void clearFaceRotations() {
		for (int face = 0; face < 6; face++) {
			faceRotation(face, 0);
		}
	}

	/** Draws faces even where a neighboring block would normally hide them (vanilla's "render all faces"). */
	public void renderAllFaces(boolean all) {
		((RetroBlockRendererAccess) blockRenderer).retroapi$setSkipFaceCulling(all);
	}

	/**
	 * Draws one face with an explicit sub-rectangle of a sprite, in 0-16 pixel coordinates, optionally
	 * mirrored.
	 *
	 * <pre>
	 * // top-left quarter of the sprite, on the north face
	 * ctx.renderFaceUv(2, sprite, 0, 0, 8, 8, false);
	 * </pre>
	 *
	 * Coordinates are the block's current bounding box, so shrinking the box still works if you want it;
	 * the lighting is the flat per-face shade (call {@link #renderLitFace} for the vanilla-lit variant).
	 */
	public void renderFaceUv(int face, int sprite, double u0, double v0, double u1, double v1, boolean flipU) {
		double su0 = RetroAtlas.terrainU(sprite, flipU ? u1 : u0);
		double su1 = RetroAtlas.terrainU(sprite, flipU ? u0 : u1);
		double sv0 = RetroAtlas.terrainV(sprite, v0);
		double sv1 = RetroAtlas.terrainV(sprite, v1);

		double minX = x + block.minX, maxX = x + block.maxX;
		double minY = y + block.minY, maxY = y + block.maxY;
		double minZ = z + block.minZ, maxZ = z + block.maxZ;

		Tessellator t = Tessellator.INSTANCE;
		float shade = FACE_SHADES[face];
		int[] n = FACE_NORMALS[face];
		float brightness = block.getLuminance(world, x + n[0], y + n[1], z + n[2]);
		t.color(shade * brightness, shade * brightness, shade * brightness);

		switch (face) {
			case 0: // bottom (-Y)
				t.vertex(minX, minY, maxZ, su0, sv1);
				t.vertex(minX, minY, minZ, su0, sv0);
				t.vertex(maxX, minY, minZ, su1, sv0);
				t.vertex(maxX, minY, maxZ, su1, sv1);
				break;
			case 1: // top (+Y)
				t.vertex(maxX, maxY, maxZ, su1, sv1);
				t.vertex(maxX, maxY, minZ, su1, sv0);
				t.vertex(minX, maxY, minZ, su0, sv0);
				t.vertex(minX, maxY, maxZ, su0, sv1);
				break;
			case 2: // north (-Z)
				t.vertex(minX, maxY, minZ, su1, sv0);
				t.vertex(maxX, maxY, minZ, su0, sv0);
				t.vertex(maxX, minY, minZ, su0, sv1);
				t.vertex(minX, minY, minZ, su1, sv1);
				break;
			case 3: // south (+Z)
				t.vertex(minX, maxY, maxZ, su0, sv0);
				t.vertex(minX, minY, maxZ, su0, sv1);
				t.vertex(maxX, minY, maxZ, su1, sv1);
				t.vertex(maxX, maxY, maxZ, su1, sv0);
				break;
			case 4: // west (-X)
				t.vertex(minX, maxY, maxZ, su1, sv0);
				t.vertex(minX, maxY, minZ, su0, sv0);
				t.vertex(minX, minY, minZ, su0, sv1);
				t.vertex(minX, minY, maxZ, su1, sv1);
				break;
			default: // east (+X)
				t.vertex(maxX, minY, maxZ, su1, sv1);
				t.vertex(maxX, minY, minZ, su0, sv1);
				t.vertex(maxX, maxY, minZ, su0, sv0);
				t.vertex(maxX, maxY, maxZ, su1, sv0);
				break;
		}
	}

	/** {@link #renderFaceUv} without mirroring. */
	public void renderFaceUv(int face, int sprite, double u0, double v0, double u1, double v1) {
		renderFaceUv(face, sprite, u0, v0, u1, v1, false);
	}

	/**
	 * Draws one QUARTER of a sprite on a face - the corner-by-corner pass a connected-texture block
	 * makes.
	 *
	 * @param corner 0 top-left, 1 top-right, 2 bottom-left, 3 bottom-right
	 */
	public void renderFaceCorner(int face, int sprite, int corner, boolean flipU) {
		double u0 = (corner & 1) == 0 ? 0.0 : 8.0;
		double v0 = corner < 2 ? 0.0 : 8.0;
		renderFaceUv(face, sprite, u0, v0, u0 + 8.0, v0 + 8.0, flipU);
	}

	public void renderBottomFace(int sprite) { blockRenderer.renderBottomFace(block, x, y, z, sprite); }
	public void renderTopFace(int sprite) { blockRenderer.renderTopFace(block, x, y, z, sprite); }
	public void renderNorthFace(int sprite) { blockRenderer.renderEastFace(block, x, y, z, sprite); }
	public void renderSouthFace(int sprite) { blockRenderer.renderWestFace(block, x, y, z, sprite); }
	public void renderWestFace(int sprite) { blockRenderer.renderNorthFace(block, x, y, z, sprite); }
	public void renderEastFace(int sprite) { blockRenderer.renderSouthFace(block, x, y, z, sprite); }
}
