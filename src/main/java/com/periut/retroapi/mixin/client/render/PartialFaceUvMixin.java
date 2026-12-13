package com.periut.retroapi.mixin.client.render;

import com.periut.retroapi.client.model.RetroAtlas;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.block.BlockRenderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * Puts a partial block's texture where a whole block's texture would be, on the two faces beta
 * draws mirrored.
 *
 * <p>Every face method picks texture coordinates from the block's bounding box, but two emit their
 * horizontal coordinate reversed:
 *
 * <pre>
 * renderEastFace  (-Z): the vertex at maxX is given the U computed from minX
 * renderSouthFace (+X): the vertex at minZ is given the U computed from maxZ
 * </pre>
 *
 * On a full cube that only mirrors the tile (a beta quirk kept as the intended look). On a
 * <em>partial</em> box it also picks the wrong half: a stair's upper step (x 0.5 to 1) shows
 * columns 8 to 16 where a whole block shows 0 to 8, a visible seam along every staircase.
 *
 * <p>The fix keeps the mirroring and picks the sub-rectangle it implies: a point at {@code c}
 * across the block shows column {@code 16 - 16c}. A full face keeps vanilla's exact coordinates.
 *
 * <p>The vertex call is redirected, rather than the local patched, so the coordinate derives from
 * the vertex's own position instead of a compiler-dependent local slot.
 */
@Mixin(BlockRenderManager.class)
@Environment(EnvType.CLIENT)
public abstract class PartialFaceUvMixin {

	@Shadow public int textureOverride;
	@Shadow public boolean flipTextureHorizontally;
	@Shadow public int eastFaceRotation;
	@Shadow public int southFaceRotation;

	@WrapOperation(method = "renderEastFace",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Tessellator;vertex(DDDDD)V"))
	private void retroapi$alignEastFaceUv(Tessellator tessellator, double vx, double vy, double vz,
			double u, double v, Operation<Void> original, Block block, double x, double y, double z, int texture) {
		original.call(tessellator, vx, vy, vz,
			retroapi$alignedU(u, vx - x, block.minX, block.maxX, texture, eastFaceRotation), v);
	}

	@WrapOperation(method = "renderSouthFace",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Tessellator;vertex(DDDDD)V"))
	private void retroapi$alignSouthFaceUv(Tessellator tessellator, double vx, double vy, double vz,
			double u, double v, Operation<Void> original, Block block, double x, double y, double z, int texture) {
		original.call(tessellator, vx, vy, vz,
			retroapi$alignedU(u, vz - z, block.minZ, block.maxZ, texture, southFaceRotation), v);
	}

	/**
	 * The texture column this vertex should sit at, given that the face reads its texture backwards.
	 *
	 * @param original what vanilla computed, returned untouched whenever the correction cannot apply
	 * @param local    the vertex's position across the block, 0 to 1
	 * @param min      the box's low edge on that axis
	 * @param max      the box's high edge on that axis
	 */
	@Unique
	private double retroapi$alignedU(double original, double local, double min, double max,
			int texture, int rotation) {
		// A whole face already lands correctly, and its numbers are vanilla's to the last decimal.
		if (min <= 0.0 && max >= 1.0) {
			return original;
		}
		// Out-of-range bounds get the whole tile from vanilla's own clamp; a rotation permutes the
		// coordinates so this no longer knows which one it is holding; and a caller asking for a flip
		// is asking for exactly the mirroring this would undo. Leave all three alone.
		if (min < 0.0 || max > 1.0 || rotation != 0 || flipTextureHorizontally) {
			return original;
		}

		int tile = this.textureOverride >= 0 ? this.textureOverride : texture;

		// Mirrored: the near edge of the box shows the far end of the tile. The epsilon is vanilla's,
		// kept on the same edge it keeps it on, so the tile still stops a hair short of its neighbour.
		boolean atMin = Math.abs(local - min) <= Math.abs(local - max);
		double pixel = atMin ? (16.0 - min * 16.0 - 0.01) : (16.0 - max * 16.0);

		// Through RetroAtlas, never by hand: vanilla's arithmetic here assumes a 256px sheet of
		// 16px tiles, but the sheet actually sampled is RetroAPI's expanded atlas (or StationAPI's
		// dynamically sized one), so hand-rolled coordinates land in the wrong place.
		return RetroAtlas.terrainU(tile, pixel);
	}
}
