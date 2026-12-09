package com.periut.retroapi.client.model.test;

import com.periut.retroapi.client.model.RetroBakedModel;
import com.periut.retroapi.client.model.RetroModel;
import com.periut.retroapi.client.texture.RetroFaceUv;
import com.periut.retroapi.register.block.RetroTextures;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

/**
 * Offline check that blockstate variant rotations, element rotations and uvlock bake with
 * vanilla (1.8+) semantics: "x":90 turns up to north, "y":90 turns north to east, x applies
 * before y, element rotation angles are right-handed about their axis, and uvlock keeps
 * projected UVs world-aligned. Plain {@code main}; exits non-zero on the first failure.
 */
public final class ModelRotationTest {

	private static final String[] FACES = {"down", "up", "north", "south", "west", "east"};
	private static int checks;

	private static void check(String name, boolean ok) {
		checks++;
		if (!ok) {
			System.err.println("FAIL: " + name);
			System.exit(1);
		}
	}

	private static boolean near(float a, float b) {
		return Math.abs(a - b) < 1.0e-4f;
	}

	/** A model of one element with all six faces, uv derived like vanilla, cullface = own face. */
	private static RetroModel box(float[] from, float[] to, RetroModel.Rotation rotation) {
		RetroModel model = new RetroModel();
		model.textures.put("t", RetroTextures.addBlockTexture(NamespacedIdentifiers.from("t", "rot")));
		RetroModel.Element e = new RetroModel.Element(from, to, true, rotation);
		for (int f = 0; f < 6; f++) {
			float[] a = new float[2], b = new float[2];
			// vanilla default uv = element bounds projected on the face
			RetroFaceUv.project(f, from[0], from[1], from[2], a);
			RetroFaceUv.project(f, to[0], to[1], to[2], b);
			e.faces[f] = new RetroModel.Face(new float[]{Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1])}, "t", f, 0, -1);
		}
		model.elements.add(e);
		return model;
	}

	/** Bounding box (block space * 16) of all baked vertices. */
	private static float[] bounds(RetroBakedModel baked) {
		float[] b = {99, 99, 99, -99, -99, -99};
		for (RetroBakedModel.BakedQuad q : baked.quads) {
			for (int v = 0; v < 4; v++) {
				for (int k = 0; k < 3; k++) {
					float p = q.positions[v * 3 + k] * 16;
					b[k] = Math.min(b[k], p);
					b[k + 3] = Math.max(b[k + 3], p);
				}
			}
		}
		return b;
	}

	private static void expectBounds(String name, RetroBakedModel baked, float... want) {
		float[] got = bounds(baked);
		boolean ok = true;
		for (int i = 0; i < 6; i++) ok &= near(got[i], want[i]);
		check(name + " bounds " + java.util.Arrays.toString(got), ok);
	}

	private static RetroBakedModel.BakedQuad quadFrom(RetroBakedModel baked, int originalFace) {
		return baked.quads.get(originalFace); // one element, faces baked in order 0..5
	}

	/** Outward normal of a quad from its winding (v0, v1, v2), as a face index. */
	private static int normalFace(RetroBakedModel.BakedQuad q) {
		float[] p = q.positions;
		float ax = p[3] - p[0], ay = p[4] - p[1], az = p[5] - p[2];
		float bx = p[6] - p[3], by = p[7] - p[4], bz = p[8] - p[5];
		float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
		// (v1-v0) x (v2-v1) points outward for FACE_CORNERS' CCW-from-outside winding
		float m = Math.max(Math.abs(nx), Math.max(Math.abs(ny), Math.abs(nz)));
		if (Math.abs(ny) == m) return ny > 0 ? 1 : 0;
		if (Math.abs(nz) == m) return nz > 0 ? 3 : 2;
		return nx > 0 ? 5 : 4;
	}

	public static void main(String[] args) {
		// Upper half rod: an "up-pointing" model like an end rod / laser.
		RetroModel rod = box(new float[]{6, 8, 6}, new float[]{10, 16, 10}, null);
		expectBounds("x0", RetroBakedModel.bake(rod, 0, 0), 6, 8, 6, 10, 16, 10);
		expectBounds("x90 points north", RetroBakedModel.bake(rod, 90, 0), 6, 6, 0, 10, 10, 8);
		expectBounds("x180 points down", RetroBakedModel.bake(rod, 180, 0), 6, 0, 6, 10, 8, 10);
		expectBounds("x270 points south", RetroBakedModel.bake(rod, 270, 0), 6, 6, 8, 10, 10, 16);
		expectBounds("x90 y90 points east", RetroBakedModel.bake(rod, 90, 90), 8, 6, 6, 16, 10, 10);
		expectBounds("x90 y180 points south", RetroBakedModel.bake(rod, 90, 180), 6, 6, 8, 10, 10, 16);
		expectBounds("x90 y270 points west", RetroBakedModel.bake(rod, 90, 270), 0, 6, 6, 8, 10, 10);
		expectBounds("x-90 == x270", RetroBakedModel.bake(rod, -90, 0), 6, 6, 8, 10, 10, 16);

		// North half slab: y turns it clockwise seen from above (north -> east -> south -> west).
		RetroModel slab = box(new float[]{0, 0, 0}, new float[]{16, 16, 8}, null);
		expectBounds("y90 north->east", RetroBakedModel.bake(slab, 0, 90), 8, 0, 0, 16, 16, 16);
		expectBounds("y180 north->south", RetroBakedModel.bake(slab, 0, 180), 0, 0, 8, 16, 16, 16);
		expectBounds("y270 north->west", RetroBakedModel.bake(slab, 0, 270), 0, 0, 0, 8, 16, 16);
		expectBounds("x90 north->down", RetroBakedModel.bake(slab, 90, 0), 0, 0, 0, 16, 8, 16);

		// Face, cullface and winding follow the geometry for every rotation; uvlock keeps the
		// full cube's UVs on the world projection of the final vertex.
		RetroModel cube = box(new float[]{0, 0, 0}, new float[]{16, 16, 16}, null);
		int[] upTo = new int[4];
		for (int x = 0; x < 360; x += 90) {
			for (int y = 0; y < 360; y += 90) {
				for (boolean lock : new boolean[]{false, true}) {
					RetroBakedModel baked = RetroBakedModel.bake(cube, x, y, lock);
					boolean[] seen = new boolean[6];
					for (int f = 0; f < 6; f++) {
						RetroBakedModel.BakedQuad q = quadFrom(baked, f);
						String tag = "x" + x + " y" + y + " " + FACES[f];
						seen[q.lightFace] = true;
						check(tag + " cullface follows face", q.cullface == q.lightFace);
						check(tag + " winding matches face (" + normalFace(q) + " vs " + q.lightFace + ")", normalFace(q) == q.lightFace);
						float[] uv = new float[2];
						for (int v = 0; v < 4 && lock; v++) {
							RetroFaceUv.project(q.lightFace, q.positions[v * 3] * 16, q.positions[v * 3 + 1] * 16, q.positions[v * 3 + 2] * 16, uv);
							check(tag + " uvlock world-aligned", near(uv[0], q.uvs[v * 2]) && near(uv[1], q.uvs[v * 2 + 1]));
						}
					}
					for (int f = 0; f < 6; f++) check("x" + x + " y" + y + " covers " + FACES[f], seen[f]);
					if (y == 0 && !lock) upTo[x / 90] = quadFrom(baked, 1).lightFace;
				}
			}
		}
		check("up face: x0 up, x90 north, x180 down, x270 south",
			upTo[0] == 1 && upTo[1] == 2 && upTo[2] == 0 && upTo[3] == 3);

		// uvlock does not touch an unrotated variant, even with custom UVs (vanilla).
		RetroModel custom = box(new float[]{0, 0, 0}, new float[]{16, 16, 16}, null);
		RetroModel.Face south = custom.elements.get(0).faces[3];
		custom.elements.get(0).faces[3] = new RetroModel.Face(new float[]{2, 3, 6, 9}, "t", 3, 90, -1);
		RetroBakedModel plain = RetroBakedModel.bake(custom, 0, 0, false);
		RetroBakedModel locked = RetroBakedModel.bake(custom, 0, 0, true);
		boolean same = true;
		for (int i = 0; i < 8; i++) same &= near(plain.quads.get(3).uvs[i], locked.quads.get(3).uvs[i]);
		check("uvlock identity on unrotated variant", same && south != null);
		// y rotations map side faces' world projection onto itself, so custom side UVs survive.
		RetroBakedModel lockedY = RetroBakedModel.bake(custom, 0, 90, true);
		same = true;
		for (int i = 0; i < 8; i++) same &= near(plain.quads.get(3).uvs[i], lockedY.quads.get(3).uvs[i]);
		check("uvlock keeps custom side uv under y90", same && lockedY.quads.get(3).lightFace == 4);

		// Element rotation is right-handed about its axis (LWJGL Matrix4f.rotate, as vanilla FaceBakery):
		// +45 about y turns east toward north, about x turns up toward south, about z turns east toward up.
		RetroModel ry = box(new float[]{8, 8, 8}, new float[]{16, 8, 8}, new RetroModel.Rotation(new float[]{8, 8, 8}, 'y', 45, false));
		float[] by = bounds(RetroBakedModel.bake(ry, 0, 0));
		check("element y+45: east -> north-east", by[3] > 13 && by[2] < 3 && near(by[5], 8));
		RetroModel rx = box(new float[]{8, 8, 8}, new float[]{8, 16, 8}, new RetroModel.Rotation(new float[]{8, 8, 8}, 'x', 45, false));
		float[] bx = bounds(RetroBakedModel.bake(rx, 0, 0));
		check("element x+45: up -> up-south", bx[4] > 13 && bx[5] > 13 && near(bx[2], 8));
		RetroModel rz = box(new float[]{8, 8, 8}, new float[]{16, 8, 8}, new RetroModel.Rotation(new float[]{8, 8, 8}, 'z', 45, false));
		float[] bz = bounds(RetroBakedModel.bake(rz, 0, 0));
		check("element z+45: east -> up-east", bz[3] > 13 && bz[4] > 13 && near(bz[1], 8));
		RetroModel rs = box(new float[]{0, 8, 8}, new float[]{16, 8, 8}, new RetroModel.Rotation(new float[]{8, 8, 8}, 'y', 45, true));
		float[] bs = bounds(RetroBakedModel.bake(rs, 0, 0));
		check("element rescale keeps the full width on the diagonal", near(bs[0], 0) && near(bs[3], 16) && near(bs[2], 0) && near(bs[5], 16));

		System.out.println("ModelRotationTest: " + checks + " checks passed");
	}
}
