package com.periut.retroapi.client.model;

/**
 * The atlas-coordinate strategy behind {@link RetroAtlas}: maps a terrain sprite slot + a 0-16 pixel
 * coordinate to an atlas UV. An interface so the StationAPI-referencing implementation stays off the
 * verifier's radar until it is actually instantiated.
 */
public interface TerrainUv {
	double u(int slot, double pixelU);

	double v(int slot, double pixelV);

	/**
	 * Same for a sprite of the GUI-items sheet ({@code /gui/items.png}). The default is RetroAPI's own
	 * expanded 16-column item atlas; the StationAPI strategy maps onto StationAPI's stitched atlas.
	 */
	default double itemU(int slot, double pixelU) {
		int s = com.periut.retroapi.client.texture.AtlasExpander.itemSpriteSize;
		return ((slot % 16) * s + pixelU * s / 16.0) / com.periut.retroapi.client.texture.AtlasExpander.itemAtlasSize;
	}

	default double itemV(int slot, double pixelV) {
		int s = com.periut.retroapi.client.texture.AtlasExpander.itemSpriteSize;
		return ((slot / 16) * s + pixelV * s / 16.0) / com.periut.retroapi.client.texture.AtlasExpander.itemAtlasSize;
	}
}
