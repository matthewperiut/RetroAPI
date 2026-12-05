package com.periut.retroapi.client.texture;

/**
 * The single source of truth for projecting a point on a face (block space, 0..16) to a
 * world-aligned (u, v). The model path uses it for uvlock, and other render paths can share
 * it, so walls, stairs and model blocks agree on where the texture sits and seams line up.
 *
 * <p>Faces use the model convention: 0=down, 1=up, 2=north(-z), 3=south(+z), 4=west(-x),
 * 5=east(+x).</p>
 */
public final class RetroFaceUv {

	private RetroFaceUv() {
	}

	/**
	 * Writes the world-aligned (u, v) for a point on a face into {@code out} (length >= 2),
	 * in block space (0..16). {@code px/py/pz} are the point's block-space coordinates.
	 */
	public static void project(int face, float px, float py, float pz, float[] out) {
		switch (face) {
			case 0:  out[0] = px;          out[1] = 16.0f - pz; break; // down
			case 1:  out[0] = px;          out[1] = pz;         break; // up
			case 2:  out[0] = 16.0f - px;  out[1] = 16.0f - py; break; // north (-z)
			case 3:  out[0] = px;          out[1] = 16.0f - py; break; // south (+z)
			case 4:  out[0] = pz;          out[1] = 16.0f - py; break; // west (-x)
			default: out[0] = 16.0f - pz;  out[1] = 16.0f - py; break; // east (+x)
		}
	}
}
