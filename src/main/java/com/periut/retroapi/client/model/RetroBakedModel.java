package com.periut.retroapi.client.model;

import com.periut.retroapi.register.block.RetroTexture;

import java.util.ArrayList;
import java.util.List;
import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.client.texture.RetroFaceUv;

/**
 * A model baked for one variant rotation: a list of quads with positions in block space
 * (0-1), pixel UVs, the texture handle, cullface, shade flag and tint index. UVs resolve
 * to atlas coordinates at RENDER time through {@link RetroAtlas}, so atlas reloads and
 * slot reassignment never invalidate baked models.
 */
public final class RetroBakedModel {

	/** Quad winding per face, CCW seen from outside, as corner selectors {x,y,z} (0=min, 1=max). */
	private static final int[][][] FACE_CORNERS = {
		{{0,0,1},{0,0,0},{1,0,0},{1,0,1}}, // down
		{{0,1,0},{0,1,1},{1,1,1},{1,1,0}}, // up
		{{1,1,0},{1,0,0},{0,0,0},{0,1,0}}, // north
		{{0,1,1},{0,0,1},{1,0,1},{1,1,1}}, // south
		{{0,1,0},{0,0,0},{0,0,1},{0,1,1}}, // west
		{{1,1,1},{1,0,1},{1,0,0},{1,1,0}}, // east
	};

	/** Face shade factors, vanilla terrain convention (down/up/ns/we). */
	public static final float[] FACE_SHADES = {0.5F, 1.0F, 0.8F, 0.8F, 0.6F, 0.6F};

	public static final class BakedQuad {
		/** 4 vertices, xyz each, block space. */
		public final float[] positions = new float[12];
		/** 4 vertices, uv each, 0-16 pixel space. */
		public final float[] uvs = new float[8];
		public final RetroTexture texture;
		/** Cull direction after variant rotation, or -1. */
		public int cullface;
		/** The face this quad geometrically points toward (for shading), 0-5. */
		public int lightFace;
		public final boolean shade;
		public final int tintIndex;

		BakedQuad(RetroTexture texture, int cullface, int lightFace, boolean shade, int tintIndex) {
			this.texture = texture;
			this.cullface = cullface;
			this.lightFace = lightFace;
			this.shade = shade;
			this.tintIndex = tintIndex;
		}
	}

	public final List<BakedQuad> quads = new ArrayList<>();
	public final boolean ambientOcclusion;

	private RetroBakedModel(boolean ambientOcclusion) {
		this.ambientOcclusion = ambientOcclusion;
	}

	/** Bakes a model with a variant rotation (x/y in 90-degree steps), without uvlock. */
	public static RetroBakedModel bake(RetroModel model, int xRot, int yRot) {
		return bake(model, xRot, yRot, false);
	}

	/**
	 * Bakes a model with a variant rotation. With {@code uvlock}, UVs are re-derived from
	 * the FINAL (rotated) positions, so textures stay world-aligned no matter how the
	 * variant spins the geometry, which is what wall/fence side models expect.
	 */
	public static RetroBakedModel bake(RetroModel model, int xRot, int yRot, boolean uvlock) {
		RetroBakedModel baked = new RetroBakedModel(model.ambientOcclusion);
		for (RetroModel.Element element : model.elements) {
			for (int face = 0; face < 6; face++) {
				RetroModel.Face modelFace = element.faces[face];
				if (modelFace == null) {
					continue;
				}
				RetroTexture texture = model.textures.get(modelFace.texture);
				if (texture == null) {
					RetroAPI.LOGGER.warn("Model face references unresolved texture variable #{}", modelFace.texture);
					continue;
				}
				BakedQuad quad = new BakedQuad(texture, modelFace.cullface, face, element.shade, modelFace.tintIndex);

				// Corner positions from the element box (16ths to block space).
				int[][] corners = FACE_CORNERS[face];
				for (int v = 0; v < 4; v++) {
					quad.positions[v * 3] = (corners[v][0] == 0 ? element.from[0] : element.to[0]) / 16.0f;
					quad.positions[v * 3 + 1] = (corners[v][1] == 0 ? element.from[1] : element.to[1]) / 16.0f;
					quad.positions[v * 3 + 2] = (corners[v][2] == 0 ? element.from[2] : element.to[2]) / 16.0f;
				}

				// UVs: corner order is (u1,v1) (u1,v2) (u2,v2) (u2,v1) rotated by face rotation.
				float u1 = modelFace.uv[0], v1 = modelFace.uv[1], u2 = modelFace.uv[2], v2 = modelFace.uv[3];
				float[][] uvCorners = {{u1, v1}, {u1, v2}, {u2, v2}, {u2, v1}};
				int shift = ((modelFace.rotation % 360) + 360) % 360 / 90;
				for (int v = 0; v < 4; v++) {
					float[] uv = uvCorners[(v + shift) & 3];
					quad.uvs[v * 2] = uv[0];
					quad.uvs[v * 2 + 1] = uv[1];
				}

				// Element rotation (single-axis, +-45 or +-22.5 degrees), about the origin.
				if (element.rotation != null) {
					applyElementRotation(quad, element.rotation);
				}

				// Variant rotation in 90-degree steps, about the block center. Vanilla semantics:
				// x first, then y; "x":90 turns up->north, "y":90 turns north->east.
				for (int i = 0; i < ((xRot % 360) + 360) % 360 / 90; i++) {
					rotateQuadX(quad);
				}
				for (int i = 0; i < ((yRot % 360) + 360) % 360 / 90; i++) {
					rotateQuadY(quad);
				}

				// uvlock (vanilla 1.9+): carry the face's own UVs through the variant rotation, so
				// a UV that is the world projection on the original face stays the world projection
				// on the rotated one. Custom UVs and face rotations keep their offset, as in vanilla.
				if (uvlock) {
					relockUvs(quad, face, xRot, yRot);
				}

				baked.quads.add(quad);
			}
		}
		return baked;
	}

	private static void applyElementRotation(BakedQuad quad, RetroModel.Rotation rotation) {
		double radians = Math.toRadians(rotation.angle);
		float sin = (float) Math.sin(radians);
		float cos = (float) Math.cos(radians);
		float scale = rotation.rescale ? (float) (1.0 / Math.cos(Math.toRadians(Math.abs(rotation.angle)))) : 1.0f;
		float ox = rotation.origin[0] / 16.0f, oy = rotation.origin[1] / 16.0f, oz = rotation.origin[2] / 16.0f;
		for (int v = 0; v < 4; v++) {
			float x = quad.positions[v * 3] - ox;
			float y = quad.positions[v * 3 + 1] - oy;
			float z = quad.positions[v * 3 + 2] - oz;
			float nx = x, ny = y, nz = z;
			switch (rotation.axis) {
				case 'x':
					ny = y * cos - z * sin;
					nz = y * sin + z * cos;
					ny *= scale; nz *= scale;
					break;
				case 'y':
					nx = x * cos + z * sin;
					nz = -x * sin + z * cos;
					nx *= scale; nz *= scale;
					break;
				case 'z':
					nx = x * cos - y * sin;
					ny = x * sin + y * cos;
					nx *= scale; ny *= scale;
					break;
			}
			quad.positions[v * 3] = nx + ox;
			quad.positions[v * 3 + 1] = ny + oy;
			quad.positions[v * 3 + 2] = nz + oz;
		}
	}

	/**
	 * uvlock: maps each vertex's UV through the affine map that sends the world projection
	 * ({@code RetroFaceUv}) of a point on the original face to the world projection of the
	 * rotated point on the face it turned into. That is vanilla's uvlock transform: default
	 * (projected) UVs stay world-aligned, an unrotated variant is left untouched.
	 */
	private static void relockUvs(BakedQuad quad, int originalFace, int xRot, int yRot) {
		float[][] q = new float[3][2];
		float[][] basis = {{0, 0}, {16, 0}, {0, 16}};
		for (int i = 0; i < 3; i++) {
			float[] p = unproject(originalFace, basis[i][0], basis[i][1]);
			for (int s = 0; s < ((xRot % 360) + 360) % 360 / 90; s++) {
				float y = p[1] - 8, z = p[2] - 8;
				p[1] = z + 8;
				p[2] = -y + 8;
			}
			for (int s = 0; s < ((yRot % 360) + 360) % 360 / 90; s++) {
				float x = p[0] - 8, z = p[2] - 8;
				p[0] = -z + 8;
				p[2] = x + 8;
			}
			RetroFaceUv.project(quad.lightFace, p[0], p[1], p[2], q[i]);
		}
		for (int v = 0; v < 4; v++) {
			float u = quad.uvs[v * 2] / 16.0f, w = quad.uvs[v * 2 + 1] / 16.0f;
			quad.uvs[v * 2] = q[0][0] + u * (q[1][0] - q[0][0]) + w * (q[2][0] - q[0][0]);
			quad.uvs[v * 2 + 1] = q[0][1] + u * (q[1][1] - q[0][1]) + w * (q[2][1] - q[0][1]);
		}
	}

	/** Inverse of {@link RetroFaceUv#project}: a point on the face plane (through the center) for a UV. */
	private static float[] unproject(int face, float u, float v) {
		switch (face) {
			case 0:  return new float[]{u, 8, 16 - v};
			case 1:  return new float[]{u, 8, v};
			case 2:  return new float[]{16 - u, 16 - v, 8};
			case 3:  return new float[]{u, 16 - v, 8};
			case 4:  return new float[]{8, 16 - v, u};
			default: return new float[]{8, 16 - v, 16 - u};
		}
	}

	// Face remap tables for 90-degree variant rotations.
	// Vanilla "x":90 turns up to north (end rod facing=north is {"x":90}): down->south, up->north, north->down, south->up.
	private static final int[] X_FACE = {3, 2, 0, 1, 4, 5}; // down,up,north,south,west,east after +90 about X
	private static final int[] Y_FACE = {0, 1, 5, 4, 2, 3}; // after +90 about Y

	private static void rotateQuadX(BakedQuad quad) {
		for (int v = 0; v < 4; v++) {
			float y = quad.positions[v * 3 + 1] - 0.5f;
			float z = quad.positions[v * 3 + 2] - 0.5f;
			quad.positions[v * 3 + 1] = z + 0.5f;
			quad.positions[v * 3 + 2] = -y + 0.5f;
		}
		if (quad.cullface >= 0) quad.cullface = X_FACE[quad.cullface];
		quad.lightFace = X_FACE[quad.lightFace];
	}

	private static void rotateQuadY(BakedQuad quad) {
		for (int v = 0; v < 4; v++) {
			float x = quad.positions[v * 3] - 0.5f;
			float z = quad.positions[v * 3 + 2] - 0.5f;
			quad.positions[v * 3] = -z + 0.5f;
			quad.positions[v * 3 + 2] = x + 0.5f;
		}
		if (quad.cullface >= 0) quad.cullface = Y_FACE[quad.cullface];
		quad.lightFace = Y_FACE[quad.lightFace];
	}
}
