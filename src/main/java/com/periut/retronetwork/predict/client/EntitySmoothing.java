package com.periut.retronetwork.predict.client;

import com.periut.retronetwork.predict.PredictConfig;
import com.periut.retronetwork.predict.RetroPrediction;

import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.util.math.Box;

import java.util.List;

/**
 * Error-decay smoothing for client-simulated entities (items, falling sand, TNT, plus whatever mods register
 * through {@link RetroPrediction#smoothEntity}). Vanilla snaps these to every server position update; here
 * the difference is stored and 35% of what is left is applied after each tick while the entity's own physics
 * keeps running (its extrapolation), so a correction settles in about eight ticks without a jump.
 *
 * <p>Objects that come to rest on blocks (items, falling blocks, TNT) get two more rules. An update is the
 * server's position a tick or two away from the client's copy in time (the server ticks first, and the client
 * picks packets up between its own ticks), so for a moving object most of the difference lies along its
 * velocity and its own physics is about to cover it: that part is dropped, only the rest is glided. And the
 * glide collides with blocks like a move: a correction never pushes the object into the ground (which made
 * vanilla's push-out-of-block throw it back up), and an axis the world stops keeps no remaining error.
 */
public final class EntitySmoothing {

	private EntitySmoothing() {}

	/** Corrections larger than this (in blocks) are teleports and still snap. */
	private static final double SNAP_DISTANCE_SQ = 4.0 * 4.0;
	private static final double RATE = 0.35;
	/** Time offset, in ticks along the velocity, still taken for timing rather than a real difference. */
	private static final double MAX_LAG_TICKS = 3.0;

	/** Comes to rest on blocks: timing part dropped, glide collides with the world. */
	private static boolean grounded(Entity entity) {
		return Boolean.TRUE.equals(PredictConfig.PREDICT.groundedSmoothing)
			&& (entity instanceof ItemEntity || entity instanceof FallingBlockEntity || entity instanceof TntEntity);
	}

	/** Duck interface on Entity: x, y, z error still to apply, then the lead in ticks (predicted drops). */
	public interface Smoothed {
		double[] retronetwork$error();
	}

	/** Marks an entity that took over a ghost which was {@code ticks} ahead of the server's copy. */
	public static void setLead(Entity entity, int ticks) {
		((Smoothed) entity).retronetwork$error()[3] = ticks;
	}

	static void clear() {
	}

	/** Head of Entity.setPositionAndAnglesAvoidEntities. True when the correction was taken over. */
	public static boolean capture(Entity entity, double x, double y, double z, float yaw, float pitch) {
		if (!PredictConfig.on(PredictConfig.PREDICT.smoothEntities) || entity.world == null || !entity.world.isRemote
			|| !RetroPrediction.isSmoothed(entity)) {
			return false;
		}
		double[] err = ((Smoothed) entity).retronetwork$error();
		// A predicted drop runs ahead of the server's copy by the ticks it spent as a ghost; carry the server's
		// (older) position forward by that much so the correction does not pull the item back.
		double lead = err[3];
		if (lead > 0.0) {
			x += entity.velocityX * lead;
			z += entity.velocityZ * lead;
			if (!entity.onGround) y += entity.velocityY * lead;
		}
		double dx = x - entity.x, dy = y - entity.y, dz = z - entity.z;
		if (dx * dx + dy * dy + dz * dz > SNAP_DISTANCE_SQ) {
			err[0] = err[1] = err[2] = 0.0;
			// vanilla's snap only sets the position: the frame would be interpolated from the old spot, a streak
			// across the whole jump (an arrow corrected 20 blocks looked like a bullet)
			entity.prevX = entity.lastTickX = x;
			entity.prevY = entity.lastTickY = y;
			entity.prevZ = entity.lastTickZ = z;
			return false;
		}
		if (grounded(entity)) {
			// as vanilla's snap: a target inside a block (1/32 quantization) is lifted onto it
			Box at = entity.boundingBox.offset(dx, dy, dz).contract(0.03125, 0.0, 0.03125);
			List<Box> hits = entity.world.getEntityCollisions(entity, at);
			double top = Double.NEGATIVE_INFINITY;
			for (Box b : hits) top = Math.max(top, b.maxY);
			if (top > at.minY) dy += top - at.minY;
			// timing: the part along the velocity worth up to a few ticks of motion is the physics' to cover
			double vx = entity.velocityX, vy = entity.velocityY, vz = entity.velocityZ;
			double v2 = vx * vx + vy * vy + vz * vz;
			if (v2 > 1.0E-6) {
				double t = (dx * vx + dy * vy + dz * vz) / v2;
				if (Math.abs(t) <= MAX_LAG_TICKS) {
					dx -= t * vx;
					dy -= t * vy;
					dz -= t * vz;
				}
			}
		}
		if (com.periut.retronetwork.predict.debug.PredictBench.ACTIVE) {
			double left = Math.sqrt(err[0] * err[0] + err[1] * err[1] + err[2] * err[2]);
			com.periut.retronetwork.predict.RetroPredict.LOGGER.info(String.format(
				"[PBENCH] t%d smooth e%d correction %.3f (vanilla would snap this far; %.3f of the last one still unapplied)",
				PredictClient.tickNow(), entity.id, Math.sqrt(dx * dx + dy * dy + dz * dz), left));
		}
		err[0] = dx;
		err[1] = dy;
		err[2] = dz;
		entity.yaw = yaw;
		entity.pitch = pitch;
		return true;
	}

	/** After the entity's tick in World.updateEntity. */
	public static void step(Entity entity) {
		if (entity.world == null || !entity.world.isRemote) return;
		double[] err = ((Smoothed) entity).retronetwork$error();
		if (err[0] == 0.0 && err[1] == 0.0 && err[2] == 0.0) return;
		double fx, fy, fz;
		if (err[0] * err[0] + err[1] * err[1] + err[2] * err[2] < 1.0E-6) {
			fx = err[0];
			fy = err[1];
			fz = err[2];
		} else {
			fx = err[0] * RATE;
			fy = err[1] * RATE;
			fz = err[2] * RATE;
		}
		if (grounded(entity)) {
			// collide like a move (y, then x, then z); an axis the world stops drops its remaining error
			Box box = entity.boundingBox;
			List<Box> boxes = entity.world.getEntityCollisions(entity, box.stretch(fx, fy, fz));
			double cy = fy, cx = fx, cz = fz;
			for (Box b : boxes) cy = b.getYOffset(box, cy);
			box = box.offset(0.0, cy, 0.0);
			for (Box b : boxes) cx = b.getXOffset(box, cx);
			box = box.offset(cx, 0.0, 0.0);
			for (Box b : boxes) cz = b.getZOffset(box, cz);
			if (cx != fx) { err[0] = fx = cx; }
			if (cy != fy) { err[1] = fy = cy; }
			if (cz != fz) { err[2] = fz = cz; }
		}
		err[0] -= fx;
		err[1] -= fy;
		err[2] -= fz;
		if (err[0] * err[0] + err[1] * err[1] + err[2] * err[2] < 1.0E-8) {
			err[0] = err[1] = err[2] = 0.0;
		}
		entity.setPosition(entity.x + fx, entity.y + fy, entity.z + fz);
	}
}
