package com.periut.retroapi.client.model;

import com.periut.retroapi.client.texture.AtlasExpander;
import net.fabricmc.loader.api.FabricLoader;

/**
 * UV helper for the model renderer: maps (slot, pixel coordinate 0-16) to atlas UV. Read at RENDER time,
 * so atlas reloads and slot reassignment (mutable RetroTexture.id) are always reflected.
 *
 * <p>The strategy is chosen ONCE at class load into a {@code static final} {@link TerrainUv}: without
 * StationAPI, RetroAPI's own expanded atlas ({@link Grid}); with StationAPI, {@code StationAtlasUv} (the
 * slot is a StationAPI sprite index on its dynamically-sized atlas, where the 256px grid does not exist).
 * A constant field lets the JIT devirtualize and inline it, so the per-vertex path has no StationAPI branch.
 */
public final class RetroAtlas {

	private static final TerrainUv IMPL = chooseStrategy();

	private RetroAtlas() {}

	public static double terrainU(int slot, double uPx) {
		return IMPL.u(slot, uPx);
	}

	public static double terrainV(int slot, double vPx) {
		return IMPL.v(slot, vPx);
	}

	/**
	 * UV of a pixel (0-16) of a GUI-items sprite ({@code Item.getTextureId}), for code that binds
	 * {@code /gui/items.png} and draws a sprite by hand. Never compute this as {@code slot % 16 / 256}:
	 * RetroAPI grows the items sheet, and under StationAPI binding {@code /gui/items.png} binds
	 * StationAPI's stitched atlas, where sprites are not on a 16-column grid at all.
	 */
	public static double itemU(int slot, double uPx) {
		return IMPL.itemU(slot, uPx);
	}

	public static double itemV(int slot, double vPx) {
		return IMPL.itemV(slot, vPx);
	}

	/**
	 * UV of a pixel (0-16) of sprite {@code slot} on the sheet {@code path} was bound from:
	 * {@code /terrain.png} and {@code /gui/items.png} resolve through the active atlas (RetroAPI's
	 * expanded one, or StationAPI's); any other path is taken as a plain 256x256 sheet of 16px tiles.
	 */
	public static double sheetU(String path, int slot, double uPx) {
		if (TERRAIN.equals(path)) return IMPL.u(slot, uPx);
		if (ITEMS.equals(path)) return IMPL.itemU(slot, uPx);
		return ((slot % 16) * 16 + uPx) / 256.0;
	}

	public static double sheetV(String path, int slot, double vPx) {
		if (TERRAIN.equals(path)) return IMPL.v(slot, vPx);
		if (ITEMS.equals(path)) return IMPL.itemV(slot, vPx);
		return ((slot / 16) * 16 + vPx) / 256.0;
	}

	/** The two sheets a vanilla sprite index refers to. */
	public static final String TERRAIN = "/terrain.png";
	public static final String ITEMS = "/gui/items.png";

	/**
	 * The StationAPI strategy lives in the optional {@code retroapi-stationapi} mod and is loaded
	 * reflectively by class name, so core carries no StationAPI reference.
	 */
	private static TerrainUv chooseStrategy() {
		if (FabricLoader.getInstance().isModLoaded("stationapi")) {
			try {
				return (TerrainUv) Class.forName("com.periut.retroapi.stationapi.StationAtlasUv")
					.getDeclaredConstructor().newInstance();
			} catch (ReflectiveOperationException | LinkageError e) {
				throw new IllegalStateException("StationAPI present but RetroAPI StationAPI atlas strategy failed to load", e);
			}
		}
		return new Grid();
	}

	/** RetroAPI's own expanded-atlas grid math (sprite-size aware, 16-column over the expanded atlas size). */
	private static final class Grid implements TerrainUv {
		@Override
		public double u(int slot, double uPx) {
			int spriteSize = AtlasExpander.terrainSpriteSize;
			return ((slot % 16) * spriteSize + uPx * spriteSize / 16.0) / AtlasExpander.terrainAtlasSize;
		}

		@Override
		public double v(int slot, double vPx) {
			int spriteSize = AtlasExpander.terrainSpriteSize;
			return ((slot / 16) * spriteSize + vPx * spriteSize / 16.0) / AtlasExpander.terrainAtlasSize;
		}
	}
}
