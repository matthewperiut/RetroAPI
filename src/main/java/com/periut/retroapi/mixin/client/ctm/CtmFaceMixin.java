package com.periut.retroapi.mixin.client.ctm;

import com.periut.retroapi.client.ctm.RetroCtm;
import com.periut.retroapi.client.ctm.RetroEdges;
import com.periut.retroapi.client.texture.AtlasExpander;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Connected textures and texture edges, as each world face enters the six face methods. Every cube path (smooth,
 * flat, cactus, door, RetroAPI models and custom render types drawing through the context), and RetroDragon's
 * threaded mesher, which drives this same renderer, pass through here, so this is the one hook.
 *
 * <p>A face that needs neither keeps going untouched (one array read each). One that does is drawn again from
 * here, with the connected sprite, and, for a texture with edges ({@link RetroEdges}) cut short of its edge, in up
 * to nine pieces whose texture coordinates are shifted onto the texture's own edge pixels. State is per renderer
 * instance (each mesher thread has its own). Off under StationAPI (RetroAPIMixinPlugin).
 */
@Mixin(BlockRenderManager.class)
@Environment(EnvType.CLIENT)
public class CtmFaceMixin {
	@Shadow private BlockView blockView;
	@Shadow private int textureOverride;
	@Shadow private boolean flipTextureHorizontally;
	@Shadow private int eastFaceRotation;
	@Shadow private int westFaceRotation;
	@Shadow private int southFaceRotation;
	@Shadow private int northFaceRotation;
	@Shadow private int topFaceRotation;
	@Shadow private int bottomFaceRotation;

	@Unique private boolean retroapi$inside;
	/** Added to the u and v of every vertex while a piece is drawn, in atlas units. */
	@Unique private double retroapi$du, retroapi$dv;

	@Inject(method = "renderBottomFace", at = @At("HEAD"), cancellable = true)
	private void retroapi$bottom(Block block, double x, double y, double z, int texture, CallbackInfo ci) {
		retroapi$face(block, x, y, z, texture, 0, ci);
	}

	@Inject(method = "renderTopFace", at = @At("HEAD"), cancellable = true)
	private void retroapi$top(Block block, double x, double y, double z, int texture, CallbackInfo ci) {
		retroapi$face(block, x, y, z, texture, 1, ci);
	}

	@Inject(method = "renderEastFace", at = @At("HEAD"), cancellable = true)
	private void retroapi$north(Block block, double x, double y, double z, int texture, CallbackInfo ci) {
		retroapi$face(block, x, y, z, texture, 2, ci);
	}

	@Inject(method = "renderWestFace", at = @At("HEAD"), cancellable = true)
	private void retroapi$south(Block block, double x, double y, double z, int texture, CallbackInfo ci) {
		retroapi$face(block, x, y, z, texture, 3, ci);
	}

	@Inject(method = "renderNorthFace", at = @At("HEAD"), cancellable = true)
	private void retroapi$west(Block block, double x, double y, double z, int texture, CallbackInfo ci) {
		retroapi$face(block, x, y, z, texture, 4, ci);
	}

	@Inject(method = "renderSouthFace", at = @At("HEAD"), cancellable = true)
	private void retroapi$east(Block block, double x, double y, double z, int texture, CallbackInfo ci) {
		retroapi$face(block, x, y, z, texture, 5, ci);
	}

	@ModifyArg(method = {"renderBottomFace", "renderTopFace", "renderEastFace", "renderWestFace", "renderNorthFace", "renderSouthFace"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Tessellator;vertex(DDDDD)V"), index = 3)
	private double retroapi$shiftU(double u) {
		return u + this.retroapi$du;
	}

	@ModifyArg(method = {"renderBottomFace", "renderTopFace", "renderEastFace", "renderWestFace", "renderNorthFace", "renderSouthFace"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Tessellator;vertex(DDDDD)V"), index = 4)
	private double retroapi$shiftV(double v) {
		return v + this.retroapi$dv;
	}

	@Unique
	private void retroapi$face(Block block, double x, double y, double z, int texture, int face, CallbackInfo ci) {
		// Inside: a piece this hook is drawing. textureOverride: the breaking overlay, left as it is.
		if (this.retroapi$inside || this.textureOverride >= 0) return;
		int sprite = this.blockView == null ? texture
			: RetroCtm.sprite(this.blockView, block, (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), face,
				texture, false, RetroCtm.planeOf(block, face), RetroCtm.reach(block, face));
		int edges = RetroEdges.of(texture);
		if (edges != 0 && (this.flipTextureHorizontally || retroapi$rotation(face) != 0)) edges = 0;
		if (sprite == texture && edges == 0) return;
		ci.cancel();
		this.retroapi$inside = true;
		try {
			if (!retroapi$slice(block, x, y, z, sprite, face, edges)) {
				retroapi$draw(block, x, y, z, sprite, face);
			}
		} finally {
			this.retroapi$inside = false;
			this.retroapi$du = 0.0;
			this.retroapi$dv = 0.0;
		}
	}

	/**
	 * Draws the face in pieces when it stops short of a texture edge that has a frame: a strip along each cut edge
	 * samples the texture's edge pixels, the rest maps as usual. Along stretches where another face of the same
	 * block continues this one in its plane ({@link RetroEdges#setSiblings}), the strip is left out. False when
	 * nothing is cut.
	 */
	@Unique
	private boolean retroapi$slice(Block block, double x, double y, double z, int sprite, int face, int edges) {
		// Worked in texture space. Beta mirrors u on two faces (renderEastFace, renderSouthFace) per draw call, so a
		// part face there showed the wrong half of its texture, flipped; each piece is shifted to the columns the
		// whole face would show at that spot, as modern does.
		boolean mirrored = face == 2 || face == 5;
		double[] rect = retroapi$texRect(face, block.minX, block.minY, block.minZ, block.maxX, block.maxY, block.maxZ);
		double u0 = rect[0], u1 = rect[1], v0 = rect[2], v1 = rect[3];
		final double eps = 1.0E-4;
		if (u0 < -eps || u1 > 16 + eps || v0 < -eps || v1 > 16 + eps) return false;
		int l = RetroEdges.left(edges), r = RetroEdges.right(edges), t = RetroEdges.top(edges), b = RetroEdges.bottom(edges);
		boolean cl = l > 0 && u0 > eps, cr = r > 0 && u1 < 16 - eps, ct = t > 0 && v0 > eps, cb = b > 0 && v1 < 16 - eps;
		// A face too small for both strips keeps the frame of neither on that axis.
		if ((cl ? l : 0) + (cr ? r : 0) > u1 - u0 + eps) cl = cr = false;
		if ((ct ? t : 0) + (cb ? b : 0) > v1 - v0 + eps) ct = cb = false;
		boolean partialMirror = mirrored && (u0 > eps || u1 < 16 - eps);
		if (!cl && !cr && !ct && !cb && !partialMirror) return false;

		// Sibling faces in this plane, in texture pixels: {u0, u1, v0, v1}.
		double plane = RetroCtm.planeOf(block, face);
		int axis = face < 2 ? 1 : face < 4 ? 2 : 0;
		java.util.List<double[]> sib = new java.util.ArrayList<>();
		double[][] all = RetroEdges.siblings();
		if (all != null && (cl || cr || ct || cb)) {
			for (double[] q : all) {
				if (q == null || (int) q[0] != face || Math.abs(q[1 + axis] - plane) > eps) continue;
				double[] sr = retroapi$texRect(face, q[1], q[2], q[3], q[4], q[5], q[6]);
				if (Math.abs(sr[0] - u0) < eps && Math.abs(sr[1] - u1) < eps && Math.abs(sr[2] - v0) < eps && Math.abs(sr[3] - v1) < eps) continue;
				sib.add(sr);
			}
		}
		// Cell boundaries: the strips, and where a sibling along a cut edge starts or stops.
		java.util.TreeSet<Double> us = new java.util.TreeSet<>(), vs = new java.util.TreeSet<>();
		us.add(u0); us.add(u1); vs.add(v0); vs.add(v1);
		if (cl) us.add(u0 + l);
		if (cr) us.add(u1 - r);
		if (ct) vs.add(v0 + t);
		if (cb) vs.add(v1 - b);
		for (double[] sr : sib) {
			if (Math.abs(sr[3] - v0) < eps || Math.abs(sr[2] - v1) < eps) {
				if (sr[0] > u0 && sr[0] < u1) us.add(sr[0]);
				if (sr[1] > u0 && sr[1] < u1) us.add(sr[1]);
			}
			if (Math.abs(sr[1] - u0) < eps || Math.abs(sr[0] - u1) < eps) {
				if (sr[2] > v0 && sr[2] < v1) vs.add(sr[2]);
				if (sr[3] > v0 && sr[3] < v1) vs.add(sr[3]);
			}
		}
		Double[] ua = us.toArray(new Double[0]), va = vs.toArray(new Double[0]);

		double minX = block.minX, minY = block.minY, minZ = block.minZ, maxX = block.maxX, maxY = block.maxY, maxZ = block.maxZ;
		double atlas = AtlasExpander.terrainAtlasSize;
		try {
			for (int i = 0; i + 1 < ua.length; i++) {
				double ta = ua[i], tb = ua[i + 1];
				if (tb - ta <= eps) continue;
				double um = (ta + tb) / 2;
				for (int j = 0; j + 1 < va.length; j++) {
					double vs0 = va[j], vs1 = va[j + 1];
					if (vs1 - vs0 <= eps) continue;
					double vm = (vs0 + vs1) / 2;
					// Where in the texture this cell reads from: its own spot, or an edge strip's source.
					double su = ta, sv = vs0;
					if (cl && tb <= u0 + l + eps && !retroapi$continued(sib, 0, u0, vm)) su = ta - u0;
					else if (cr && ta >= u1 - r - eps && !retroapi$continued(sib, 1, u1, vm)) su = 16 - (u1 - ta);
					if (ct && vs1 <= v0 + t + eps && !retroapi$continued(sib, 2, v0, um)) sv = vs0 - v0;
					else if (cb && vs0 >= v1 - b - eps && !retroapi$continued(sib, 3, v1, um)) sv = 16 - (v1 - vs0);
					// The cell's position along u (mirrored faces: u runs against the axis).
					double p0 = mirrored ? 16 - tb : ta, p1 = mirrored ? 16 - ta : tb;
					if (face < 2) {
						block.minX = p0 / 16; block.maxX = p1 / 16; block.minZ = vs0 / 16; block.maxZ = vs1 / 16;
					} else if (face < 4) {
						block.minX = p0 / 16; block.maxX = p1 / 16; block.minY = 1 - vs1 / 16; block.maxY = 1 - vs0 / 16;
					} else {
						block.minZ = p0 / 16; block.maxZ = p1 / 16; block.minY = 1 - vs1 / 16; block.maxY = 1 - vs0 / 16;
					}
					// Vanilla samples [p0, p1] (flipped within the cell on mirrored faces); shift it onto [su, su + width].
					this.retroapi$du = (su - p0) / atlas;
					this.retroapi$dv = (sv - vs0) / atlas;
					retroapi$draw(block, x, y, z, sprite, face);
				}
			}
		} finally {
			block.minX = minX; block.minY = minY; block.minZ = minZ; block.maxX = maxX; block.maxY = maxY; block.maxZ = maxZ;
		}
		return true;
	}

	/**
	 * A face's area in its texture, in pixels, as a whole face maps it: {u0, u1, v0, v1}. On the two mirrored faces
	 * (2, 5) u runs against the axis (u = 16 - x, or 16 - z).
	 */
	@Unique
	private static double[] retroapi$texRect(int face, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		if (face < 2) return new double[]{minX * 16, maxX * 16, minZ * 16, maxZ * 16};
		if (face == 2) return new double[]{16 - maxX * 16, 16 - minX * 16, 16 - maxY * 16, 16 - minY * 16};
		if (face == 3) return new double[]{minX * 16, maxX * 16, 16 - maxY * 16, 16 - minY * 16};
		if (face == 4) return new double[]{minZ * 16, maxZ * 16, 16 - maxY * 16, 16 - minY * 16};
		return new double[]{16 - maxZ * 16, 16 - minZ * 16, 16 - maxY * 16, 16 - minY * 16};
	}

	/**
	 * Whether a sibling face continues across a cut edge at this point: edge 0 left (at u = at, point v = along),
	 * 1 right, 2 top (at v = at, point u = along), 3 bottom.
	 */
	@Unique
	private static boolean retroapi$continued(java.util.List<double[]> sib, int edge, double at, double along) {
		final double eps = 1.0E-4;
		for (double[] sr : sib) {
			boolean touches = switch (edge) {
				case 0 -> Math.abs(sr[1] - at) < eps;
				case 1 -> Math.abs(sr[0] - at) < eps;
				case 2 -> Math.abs(sr[3] - at) < eps;
				default -> Math.abs(sr[2] - at) < eps;
			};
			if (!touches) continue;
			if (edge < 2 ? along > sr[2] && along < sr[3] : along > sr[0] && along < sr[1]) return true;
		}
		return false;
	}

	@Unique
	private int retroapi$rotation(int face) {
		return switch (face) {
			case 0 -> this.bottomFaceRotation;
			case 1 -> this.topFaceRotation;
			case 2 -> this.eastFaceRotation;
			case 3 -> this.westFaceRotation;
			case 4 -> this.northFaceRotation;
			default -> this.southFaceRotation;
		};
	}

	@Unique
	private void retroapi$draw(Block block, double x, double y, double z, int sprite, int face) {
		BlockRenderManager self = (BlockRenderManager) (Object) this;
		switch (face) {
			case 0 -> self.renderBottomFace(block, x, y, z, sprite);
			case 1 -> self.renderTopFace(block, x, y, z, sprite);
			case 2 -> self.renderEastFace(block, x, y, z, sprite);
			case 3 -> self.renderWestFace(block, x, y, z, sprite);
			case 4 -> self.renderNorthFace(block, x, y, z, sprite);
			default -> self.renderSouthFace(block, x, y, z, sprite);
		}
	}
}
