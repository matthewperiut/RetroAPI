package com.periut.retroapi.client.model;

/**
 * The atlas-coordinate strategy behind {@link RetroAtlas}: maps a terrain sprite slot + a 0-16 pixel
 * coordinate to an atlas UV. An interface so the StationAPI-referencing implementation stays off the
 * verifier's radar until it is actually instantiated.
 */
public interface TerrainUv {
	double u(int slot, double pixelU);

	double v(int slot, double pixelV);
}
