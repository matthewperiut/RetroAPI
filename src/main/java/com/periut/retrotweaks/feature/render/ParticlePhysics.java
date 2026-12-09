package com.periut.retrotweaks.feature.render;

import java.util.List;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.particle.Particle;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * The two particle options in the Particles category. Both are called from client mixins on
 * {@code Entity}, only for {@link Particle}s, and only while their option is on.
 *
 * <p>No allocation: lookups go through the world, collision tests through
 * {@code World.getEntityCollisions} (the same call, list and lock vanilla's {@code Entity.move} and
 * RetroDragon's threaded mesher use) with pooled {@link Box#createCached} boxes.
 */
@Environment(EnvType.CLIENT)
public final class ParticlePhysics {

	private ParticlePhysics() {}

	// ------------------------------------------------------------------ lighting

	/**
	 * "Particles Don't Darken Inside Blocks". Vanilla lights a particle with the light stored in the
	 * block at its centre. Two cases make that read 0 while the particle is plainly in the open:
	 *
	 * <ul>
	 *   <li>The cell is an opaque block (particle spawned in a machine, sunk into a slab, a block placed
	 *       on it): opaque cells store no light. Modern versions light such a cell from its brightest
	 *       neighbour ({@code useNeighborBrightness}); so does this.
	 *   <li>The cell was just opened up (the block that was broken and spawned the particles): Beta
	 *       relights it from a queue, later, and RetroTweaks' threaded lighting later still, so the
	 *       burst of break particles samples the stale 0. The light a transparent cell ends up with is
	 *       never below its brightest neighbour minus the cell's opacity, so that is used as a floor -
	 *       exactly what the relight will produce, and a no-op once lighting is current.
	 * </ul>
	 *
	 * <p>Water: its opacity is 3 in Beta (1 in modern), so light really does drop 3 a block going down
	 * and terrain under water darkens the same; that depth darkening is kept. Only the topmost water
	 * layer is lit from the block above it, since a splash or bubble there sits at a surface that is
	 * itself drawn with the air's light.
	 *
	 * @return the brightness to use; never below {@code vanilla}
	 */
	public static float luminance(Entity particle, float vanilla) {
		World world = particle.world;
		int x = MathHelper.floor(particle.x);
		double d = (particle.boundingBox.maxY - particle.boundingBox.minY) * 0.66;
		int y = MathHelper.floor(particle.y - particle.standingEyeHeight + d);
		int z = MathHelper.floor(particle.z);
		if (y < 0 || y > 127) {
			return vanilla;
		}
		int light = world.getLightLevel(x, y, z);
		if (light >= 15) {
			return vanilla;
		}
		int id = world.getBlockId(x, y, z);
		int around = brightestNeighbour(world, x, y, z);
		if (id > 0 && id < Block.BLOCKS_OPAQUE.length && Block.BLOCKS_OPAQUE[id]) {
			light = Math.max(light, around);
		} else {
			int opacity = id > 0 && id < Block.BLOCKS_LIGHT_OPACITY.length ? Block.BLOCKS_LIGHT_OPACITY[id] : 0;
			light = Math.max(light, around - Math.max(1, opacity));
			Block block = id > 0 && id < Block.BLOCKS.length ? Block.BLOCKS[id] : null;
			if (block != null && block.material.isFluid() && y < 127 && !world.getMaterial(x, y + 1, z).isFluid()) {
				light = Math.max(light, world.getLightLevel(x, y + 1, z));
			}
		}
		float[] table = world.dimension.lightLevelToLuminance;
		return Math.max(vanilla, table[Math.min(15, Math.max(0, light))]);
	}

	private static int brightestNeighbour(World world, int x, int y, int z) {
		int m = world.getLightLevel(x, y + 1, z);
		m = Math.max(m, world.getLightLevel(x + 1, y, z));
		m = Math.max(m, world.getLightLevel(x - 1, y, z));
		m = Math.max(m, world.getLightLevel(x, y, z + 1));
		m = Math.max(m, world.getLightLevel(x, y, z - 1));
		if (y > 0) {
			m = Math.max(m, world.getLightLevel(x, y - 1, z));
		}
		return m;
	}

	// ------------------------------------------------------------------ collision

	private static final double PROBE = 1.0E-4;
	private static final double GAP = 1.0E-3;

	/**
	 * "Particle Block Collision". Vanilla particles already collide while moving ({@code Entity.move}
	 * with {@code noClip} off), but a box that starts inside a block is not stopped by it, so a particle
	 * spawned inside one, or that had a block placed on it, drifts through it. Called at the head of
	 * every {@code move}: when the particle's centre is inside a collision box, the particle is moved
	 * the shortest way out to where its whole box is free, then moves (and collides) as usual. A
	 * particle buried with no free side nearby is left alone, as vanilla would.
	 */
	public static void pushOut(Particle particle) {
		World world = particle.world;
		Box bb = particle.boundingBox;
		double cx = (bb.minX + bb.maxX) * 0.5;
		double cy = (bb.minY + bb.maxY) * 0.5;
		double cz = (bb.minZ + bb.maxZ) * 0.5;
		// Cheap reject: almost every particle is in air.
		if (world.getBlockId(MathHelper.floor(cx), MathHelper.floor(cy), MathHelper.floor(cz)) == 0) {
			return;
		}
		List<Box> hits = world.getEntityCollisions(particle,
			Box.createCached(cx - PROBE, cy - PROBE, cz - PROBE, cx + PROBE, cy + PROBE, cz + PROBE));
		if (hits.isEmpty()) {
			return;
		}
		// Union of what the centre is in; read out now, the list is reused by the next query.
		double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
		double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
		for (int i = 0; i < hits.size(); i++) {
			Box b = hits.get(i);
			minX = Math.min(minX, b.minX); minY = Math.min(minY, b.minY); minZ = Math.min(minZ, b.minZ);
			maxX = Math.max(maxX, b.maxX); maxY = Math.max(maxY, b.maxY); maxZ = Math.max(maxZ, b.maxZ);
		}
		double hx = (bb.maxX - bb.minX) * 0.5 + GAP;
		double hy = (bb.maxY - bb.minY) * 0.5 + GAP;
		double hz = (bb.maxZ - bb.minZ) * 0.5 + GAP;
		// Signed moves that clear the union on each side: -x, +x, -y, +y, -z, +z.
		double m0 = minX - hx - cx, m1 = maxX + hx - cx;
		double m2 = minY - hy - cy, m3 = maxY + hy - cy;
		double m4 = minZ - hz - cz, m5 = maxZ + hz - cz;
		int tried = 0;
		for (int n = 0; n < 6; n++) {
			int best = -1;
			double bestDist = Double.MAX_VALUE;
			for (int side = 0; side < 6; side++) {
				if ((tried & (1 << side)) != 0) continue;
				double dist = Math.abs(side == 0 ? m0 : side == 1 ? m1 : side == 2 ? m2 : side == 3 ? m3 : side == 4 ? m4 : m5);
				if (dist < bestDist) {
					bestDist = dist;
					best = side;
				}
			}
			tried |= 1 << best;
			if (bestDist > 1.0) {
				return;
			}
			double m = best == 0 ? m0 : best == 1 ? m1 : best == 2 ? m2 : best == 3 ? m3 : best == 4 ? m4 : m5;
			double dx = best < 2 ? m : 0.0, dy = best == 2 || best == 3 ? m : 0.0, dz = best > 3 ? m : 0.0;
			if (world.getEntityCollisions(particle, Box.createCached(
					bb.minX + dx, bb.minY + dy, bb.minZ + dz, bb.maxX + dx, bb.maxY + dy, bb.maxZ + dz)).isEmpty()) {
				bb.translate(dx, dy, dz);
				// Pop out rather than slide out through the block over the next frame.
				particle.x += dx; particle.y += dy; particle.z += dz;
				particle.prevX += dx; particle.prevY += dy; particle.prevZ += dz;
				if (dy != 0.0) {
					particle.velocityY = 0.0;
				}
				return;
			}
		}
	}
}
