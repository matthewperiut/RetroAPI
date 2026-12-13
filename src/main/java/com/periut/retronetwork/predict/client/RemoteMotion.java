package com.periut.retronetwork.predict.client;

import com.periut.retronetwork.predict.PredictConfig;
import com.periut.retronetwork.predict.RetroPredict;
import com.periut.retronetwork.predict.mixin.client.LivingEntityInvoker;
import com.periut.retronetwork.predict.mixin.client.OtherPlayerEntityAccessor;

import net.minecraft.client.network.OtherPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * What the client draws for remote mobs and players between server updates: predicted knockback and short
 * extrapolation. Both act on the entity's real position (so the crosshair hits what is drawn) and never touch
 * the tracked position the next server packet is applied to.
 *
 * <p><b>Knockback.</b> On a predicted hit, the server's own impulse ({@code LivingEntity.applyKnockback}) is
 * simulated with the server's ground and air friction and gravity, giving a path {@code K(t)}. The entity is drawn
 * at {@code lerped + K(t) - L(t)}, where {@code L} is the client's own lerp run on {@code K} from the tick a
 * position packet first shows the lift (see {@link #serverLerped}): it moves at once, follows the server's arc
 * and hands over to it without a jump. Once both settle the offset is zero again, so a wrong guess can never
 * leave the entity displaced. A hit the server did not confirm in time has its offset faded out.
 *
 * <p><b>Lead and extrapolation.</b> The lerped position trails the last packet by its lerp, so each remote mob and
 * player is drawn {@link #LEAD_TICKS} ticks ahead along its last packet-to-packet velocity (at most
 * {@link #EXTRA_MAX} blocks); the lead eases halfway toward its new value each tick, by at most {@link #LEAD_RATE}, so stops and turns are
 * followed without a jump; there is no lead while the entity moves vertically (jumps, knockback). If the lerp runs out before the next packet (a late packet), the lerped position itself keeps
 * moving for at most {@link #EXTRA_TICKS} ticks, and the next packet's lerp starts from there (as modern's
 * {@code InterpolationHandler} does), so the error decays over the lerp steps instead of snapping.
 */
public final class RemoteMotion {

	private RemoteMotion() {}

	static final int EXTRA_TICKS = 2;
	static final double EXTRA_MAX = 0.5;
	/** How far ahead of the lerped position remote mobs and players are drawn, in ticks of their last velocity. */
	/** Most the lead may change per tick, so a turn never makes the drawn entity jump. */
	static final double LEAD_RATE = 0.08;
	static final double LEAD_TICKS = Double.parseDouble(System.getProperty("retronetwork.predict.leadTicks", "2"));
	/** Extra ticks from the server's move to the lerped position: tracker interval wait plus lerp lag. */
	static int mobLag = Integer.getInteger("retronetwork.predict.kbMobLag", 3);
	static int playerLag = Integer.getInteger("retronetwork.predict.kbPlayerLag", 3);
	private static final int SIM_TICKS = 30;
	private static final boolean TRACE = Boolean.getBoolean("retronetwork.predict.bench.trace");

	/** Duck on LivingEntity: {lastTargetX, lastTargetZ, velX, velZ, late distance, late ticks, valid, leadX, leadZ, lastPacketTick, |velY|, lastTargetY}. */
	public interface Tracked {
		double[] retronetwork$motion();
	}

	private static final class Knockback {
		final List<double[]> path = new ArrayList<>();
		final int delay;
		double vx, vy, vz;
		double kx, ky, kz;
		/** Where the entity was drawn when hit; K is relative to it. */
		double bx, by, bz;
		boolean onGround = true, confirmed, rejected;
		int age, confirmBy;
		double fade = 1.0;
		/** Age at which the server's knockback first showed in a position packet (-1: not yet), and which tick
		 *  of K that packet carried. */
		int seenAt = -1, seenIndex, interval, steps, stepsLeft;
		/** The client's lerp of K as the server's packets will drive it: what the lerped position will show. */
		final double[] lerped = new double[3], target = new double[3];

		Knockback(int delay, int confirmBy) {
			this.delay = delay;
			this.confirmBy = confirmBy;
			this.path.add(new double[3]);
		}

		double[] at(int t) {
			if (t <= 0) return this.path.get(0);
			return this.path.get(Math.min(t, this.path.size() - 1));
		}
	}

	private static final Map<Integer, List<Knockback>> KNOCKBACK = new HashMap<>();
	/** Offset applied at the end of the last tick, per entity id. */
	private static final Map<Integer, double[]> APPLIED = new HashMap<>();

	static void clear() {
		KNOCKBACK.clear();
		APPLIED.clear();
	}

	// ------------------------------------------------------------------------------------------- knockback

	/** A hit was predicted (HitFeedback): start the server's knockback on the target. */
	static void predictKnockback(PlayerEntity attacker, LivingEntity target) {
		if (!PredictConfig.on(PredictConfig.PREDICT.knockback)) return;
		double d = attacker.x - target.x, e = attacker.z - target.z;
		double f = Math.sqrt(d * d + e * e);
		if (f < 1.0E-4) return;
		float rtt = HitFeedback.rttTicks();
		boolean player = target instanceof PlayerEntity;
		int delay = Math.round(player ? 2.0F * rtt + playerLag : rtt + mobLag);
		Knockback k = new Knockback(Math.max(1, delay), PredictClient.tick + Math.round(rtt) + 6);
		k.vx = -d / f * 0.4F;
		// The server halves the motion it has and adds 0.4 (capped there): a mob standing on the ground has
		// (0 - 0.08) * 0.98 of gravity left from its last travel, so 0.3608 up; its walking speed is ignored.
		k.vy = Math.min(0.4, -0.0784 / 2.0 + 0.4);
		k.vz = -e / f * 0.4F;
		k.bx = target.x;
		k.by = target.y;
		k.bz = target.z;
		KNOCKBACK.computeIfAbsent(target.id, id -> new ArrayList<>()).add(k);
		RetroPredict.log("knockback predicted on " + target.id + " delay " + k.delay + "t");
	}

	static void confirmKnockback(LivingEntity target) {
		List<Knockback> list = KNOCKBACK.get(target.id);
		if (list == null) return;
		for (Knockback k : list) k.confirmed = true;
	}

	/** One server-matching travel step of the simulated knockback (LivingEntity.travel without input). */
	private static void simulate(LivingEntity entity, Knockback k) {
		if (k.path.size() > SIM_TICKS) {
			k.path.add(k.path.get(k.path.size() - 1));
			return;
		}
		float friction = k.onGround ? 0.546F : 0.91F;
		double nx = k.kx + k.vx, nz = k.kz + k.vz, ny = k.ky + k.vy;
		Box base = entity.boundingBox.contract(0.03125, 0.0, 0.03125);
		if (!entity.world.getEntityCollisions(entity, base.offset(k.bx + nx - entity.x, k.by + Math.max(ny, 0.0) + 0.01 - entity.y, k.bz + nz - entity.z)).isEmpty()) {
			nx = k.kx;
			nz = k.kz;
			k.vx = k.vz = 0;
		}
		if (ny <= 0.0) {
			ny = 0.0;
			k.vy = 0.0;
			k.onGround = true;
		} else {
			k.onGround = false;
		}
		k.kx = nx;
		k.ky = ny;
		k.kz = nz;
		k.vy = (k.vy - 0.08) * 0.98F;
		k.vx *= friction;
		k.vz *= friction;
		k.path.add(new double[] {nx, ny, nz});
	}

	// ------------------------------------------------------------------------------------------- extrapolation

	/** Head of setPositionAndAnglesAvoidEntities on a remote mob or player: a new server position. */
	public static void onServerPosition(LivingEntity entity, double x, double y, double z) {
		if (entity.world == null || !entity.world.isRemote) return;
		double[] m = ((Tracked) entity).retronetwork$motion();
		snapTeleport(entity, m, x, y, z);
		// The real gap since this entity's last packet (far tiers send every 6 to 9 ticks); packets bunched into
		// one client tick fall back to the measured average interval.
		double gap = PredictClient.tick - m[9];
		double interval = gap >= 1 ? gap : Math.max(1.0F, ((AdaptiveLerp.Tracked) entity).retronetwork$lerpAverage()[0]);
		if (m[6] != 0 && gap > 20) {
			m[2] = m[3] = m[10] = 0;
		} else if (m[6] != 0) {
			double vx = (x - m[0]) / interval, vz = (z - m[1]) / interval;
			boolean sane = vx * vx + vz * vz < 0.6 * 0.6;
			// Packet deltas are 1/32-block steps and arrive bunched; average two of them.
			m[2] = sane ? (m[2] + vx) * 0.5 : 0;
			m[3] = sane ? (m[3] + vz) * 0.5 : 0;
			m[10] = Math.abs(y - m[11]) / interval;
		}
		m[0] = x;
		m[1] = z;
		m[11] = y;
		m[4] = 0;
		m[5] = 0;
		m[6] = 1;
		m[9] = PredictClient.tick;
	}

	/**
	 * A teleport (enderman, /tp, pearl): more than 4 blocks from the last packet's position, faster than 2 blocks a
	 * tick sideways or up (4 down: falling) over the packet interval. Moved there at once, as modern does, with
	 * the frame's interpolation start moved too, so no frame is drawn between the two spots; lead, knockback and
	 * the velocity history are dropped. The lerp the packet then starts goes nowhere.
	 */
	private static void snapTeleport(LivingEntity entity, double[] m, double x, double y, double z) {
		if (!PredictConfig.on(PredictConfig.PREDICT.snapTeleports) || entity.vehicle != null) return;
		double dx = x - (m[6] != 0 ? m[0] : entity.x), dy = y - (m[6] != 0 ? m[11] : entity.y), dz = z - (m[6] != 0 ? m[1] : entity.z);
		if (dx * dx + dy * dy + dz * dz <= 16.0) return;
		// a still entity sends nothing, so a long gap is not slow motion: at most one packet interval of it
		double ticks = Math.max(1.0, Math.min(PredictClient.tick - m[9], AdaptiveLerp.interval(entity)));
		if (Math.sqrt(dx * dx + dz * dz) / ticks <= 2.0 && dy / ticks <= 2.0 && -dy / ticks <= 4.0) return;
		entity.setPosition(x, y, z);
		entity.prevX = entity.lastTickX = x;
		entity.prevY = entity.lastTickY = y;
		entity.prevZ = entity.lastTickZ = z;
		APPLIED.remove(entity.id);
		KNOCKBACK.remove(entity.id);
		m[2] = m[3] = m[4] = m[5] = m[7] = m[8] = m[10] = 0;
		m[6] = 0;
		if (TRACE || com.periut.retronetwork.predict.debug.PredictBench.ACTIVE) {
			RetroPredict.LOGGER.info(String.format(java.util.Locale.ROOT, "[PBENCH] t%d teleport e%d snapped %.1f blocks over %.0ft",
				PredictClient.tick, entity.id, Math.sqrt(dx * dx + dy * dy + dz * dz), ticks));
		}
	}

	private static int lerpSteps(LivingEntity entity) {
		if (entity instanceof OtherPlayerEntity) return ((OtherPlayerEntityAccessor) entity).retronetwork$getLerpSteps();
		return ((LivingEntityInvoker) entity).retronetwork$getLerpSteps();
	}

	private static boolean blocked(LivingEntity entity, double dx, double dz) {
		return !entity.world.getEntityCollisions(entity, entity.boundingBox.contract(0.03125, 0.0, 0.03125).offset(dx, 0.01, dz)).isEmpty();
	}

	/**
	 * Lerp ran out before the next packet: keep moving along the last velocity (moves the lerped position itself,
	 * so the next packet's lerp starts from here), at most {@link #EXTRA_TICKS} ticks and, together with the lead,
	 * {@link #EXTRA_MAX} blocks.
	 */
	private static void continueLate(LivingEntity entity, double[] m) {
		if (m[6] == 0 || m[5] >= EXTRA_TICKS || lerpSteps(entity) > 0) return;
		double vx = m[2], vz = m[3];
		double len = Math.sqrt(vx * vx + vz * vz);
		if (len < 1.0E-3) return;
		double left = EXTRA_MAX - m[4] - Math.sqrt(m[7] * m[7] + m[8] * m[8]);
		if (left <= 0) return;
		if (len > left) {
			vx *= left / len;
			vz *= left / len;
			len = left;
		}
		if (blocked(entity, vx, vz)) {
			m[5] = EXTRA_TICKS;
			return;
		}
		entity.setPosition(entity.x + vx, entity.y, entity.z + vz);
		m[4] += len;
		m[5]++;
	}

	/**
	 * The drawn lead: the lerped position runs about {@link #LEAD_TICKS} behind the last packet, so draw it ahead
	 * along the last velocity by that much (capped at {@link #EXTRA_MAX}). The lead eases toward its target by
	 * half each tick, so a stop or turn is followed smoothly rather than snapped.
	 */
	private static void updateLead(LivingEntity entity, double[] m) {
		double tx = 0, tz = 0;
		// No lead while airborne (a jump or a knockback: fast and decelerating, so a lead would overshoot) or
		// while a predicted knockback is drawn.
		if (PredictConfig.on(PredictConfig.PREDICT.lead) && m[6] != 0 && PredictClient.tick - m[9] <= 6 && m[10] < 0.08 && !KNOCKBACK.containsKey(entity.id)) {
			tx = m[2] * LEAD_TICKS;
			tz = m[3] * LEAD_TICKS;
			double len = Math.sqrt(tx * tx + tz * tz);
			if (len > EXTRA_MAX) {
				tx *= EXTRA_MAX / len;
				tz *= EXTRA_MAX / len;
			}
			if (blocked(entity, tx, tz)) tx = tz = 0;
		}
		double dx = (tx - m[7]) * 0.5, dz = (tz - m[8]) * 0.5, step = Math.sqrt(dx * dx + dz * dz);
		if (step > LEAD_RATE) {
			dx *= LEAD_RATE / step;
			dz *= LEAD_RATE / step;
		}
		m[7] += dx;
		m[8] += dz;
		if (Math.abs(m[7]) < 1.0E-3 && Math.abs(m[8]) < 1.0E-3 && tx == 0 && tz == 0) m[7] = m[8] = 0;
	}

	// ------------------------------------------------------------------------------------------- per tick

	private static boolean handles(Entity entity) {
		return entity instanceof LivingEntity && !(entity instanceof ClientPlayerEntity) && entity.world != null && entity.world.isRemote;
	}

	/** Right before the entity's tick: take the drawn offset off, so the lerp works on the server's position. */
	public static void beforeTick(Entity entity) {
		if (APPLIED.isEmpty() || !handles(entity)) return;
		double[] o = APPLIED.get(entity.id);
		if (o != null) entity.setPosition(entity.x - o[0], entity.y - o[1], entity.z - o[2]);
	}

	/** Right after the entity's tick: extrapolate a late entity, then put lead and knockback offsets back on. */
	public static void afterTick(Entity entity) {
		if (!handles(entity)) return;
		LivingEntity living = (LivingEntity) entity;
		double ox = 0, oy = 0, oz = 0;
		if (PredictConfig.on(PredictConfig.PREDICT.extrapolate)) {
			double[] m = ((Tracked) entity).retronetwork$motion();
			continueLate(living, m);
			if (PredictConfig.on(PredictConfig.PREDICT.lead) || m[7] != 0 || m[8] != 0) updateLead(living, m);
			ox = m[7];
			oz = m[8];
		}
		List<Knockback> list = KNOCKBACK.isEmpty() ? null : KNOCKBACK.get(entity.id);
		if (list != null) {
			for (Iterator<Knockback> it = list.iterator(); it.hasNext(); ) {
				Knockback k = it.next();
				k.age++;
				simulate(living, k);
				if (!k.confirmed && !k.rejected && PredictClient.tick > k.confirmBy) {
					k.rejected = true;
					RetroPredict.log("knockback on " + entity.id + " not confirmed, fading");
				}
				if (k.rejected) k.fade *= 0.65;
				double[] now = k.at(k.age), then = serverLerped(living, k);
				double cx = (now[0] - then[0]) * k.fade, cy = (now[1] - then[1]) * k.fade, cz = (now[2] - then[2]) * k.fade;
				if (k.age > k.delay + 4 && (k.age > SIM_TICKS + k.delay || k.fade < 0.02) && cx * cx + cy * cy + cz * cz < 1.0E-4) {
					it.remove();
					continue;
				}
				ox += cx;
				oy += cy;
				oz += cz;
			}
			if (list.isEmpty()) KNOCKBACK.remove(entity.id);
		}
		if (ox == 0 && oy == 0 && oz == 0) {
			if (!APPLIED.isEmpty()) APPLIED.remove(entity.id);
			return;
		}
		if (TRACE && list != null) {
			double[] m = ((Tracked) entity).retronetwork$motion();
			RetroPredict.LOGGER.info(String.format(java.util.Locale.ROOT, "[PBENCH] KBO e%d t%d base=%.3f,%.3f,%.3f off=%.3f,%.3f,%.3f lead=%.3f,%.3f late=%.2f steps=%d",
				entity.id, PredictClient.tick, entity.x, entity.y, entity.z, ox, oy, oz, m[7], m[8], m[4], lerpSteps(living)));
		}
		if (list != null && !list.isEmpty()) {
			// never draw it below both where it was hit and where the server has it (the ground under either)
			double floor = Math.min(entity.y, list.get(0).by);
			if (entity.y + oy < floor) oy = floor - entity.y;
		}
		entity.setPosition(entity.x + ox, entity.y + oy, entity.z + oz);
		APPLIED.put(entity.id, new double[] {ox, oy, oz});
	}

	/**
	 * Where the lerped position will be along K this tick: nothing until the server's knockback shows in a
	 * position packet, then the client's own lerp (Beta's: each packet resets the steps, each tick moves
	 * 1/steps of the way) run on K at the entity's packet interval. So the drawn offset K(now) minus this
	 * matches the real lerp's timing and smoothing instead of assuming a fixed delay.
	 */
	private static double[] serverLerped(LivingEntity entity, Knockback k) {
		double[] m = ((Tracked) entity).retronetwork$motion();
		if (k.seenAt < 0 && m[6] != 0) {
			// the lift is the knockback's signature: a walking mob's packets already lead its lerp sideways
			double dy = m[11] - k.by;
			if (dy > 0.05) {
				k.seenAt = k.age;
				// which server tick of K the packet shows (bunched packets can skip one)
				int best = 1;
				for (int j = 2; j <= 4; j++) {
					if (Math.abs(k.at(j)[1] - dy) < Math.abs(k.at(best)[1] - dy)) best = j;
				}
				k.seenIndex = best;
				k.interval = AdaptiveLerp.interval(entity);
				k.steps = AdaptiveLerp.expectedSteps(entity);
			} else if (k.confirmed && !k.rejected && PredictClient.tick > k.confirmBy + 4) {
				k.rejected = true;
				RetroPredict.log("knockback on " + entity.id + " not seen in position packets, fading");
			}
		}
		if (k.seenAt >= 0) {
			int since = k.age - k.seenAt;
			if (since % k.interval == 0) {
				System.arraycopy(k.at(k.seenIndex + since), 0, k.target, 0, 3);
				k.stepsLeft = k.steps;
			}
			if (k.stepsLeft > 0) {
				for (int i = 0; i < 3; i++) k.lerped[i] += (k.target[i] - k.lerped[i]) / k.stepsLeft;
				k.stepsLeft--;
			}
		}
		return k.lerped;
	}
}
