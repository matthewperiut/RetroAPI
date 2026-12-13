package com.periut.retronetwork.tracking.client;

import com.periut.retronetwork.tracking.TrackingConfig;

import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.Entity;

import java.util.ArrayDeque;

/**
 * Even playback of the vehicle this player rides. Vanilla restarts a lerp of 5 ticks (boat 7) toward every
 * position update, which is fine at the server's vanilla 5-tick interval but not when updates come every
 * tick and arrive unevenly: two in one tick double the speed, none in the next stalls it. And a ridden
 * vehicle moves on its rider's movement packets, not the server tick, so even the server's per-tick positions
 * hold two steps or none. Here, once updates arrive about every tick, they are queued and replayed as a path
 * at an even, eased speed, a buffer's depth behind the newest (modern Minecraft's new minecart movement
 * likewise replays the server's lerp steps instead of lerping to each update). The vehicle's own lerp then
 * runs over {@link #STEPS} ticks toward each point, a light smoothing.
 */
public final class RiddenVehicle {

	private RiddenVehicle() {}

	/** Duck interface on MinecartEntity and BoatEntity. */
	public interface Lerp {
		State retronetwork$ride();

		void retronetwork$lerpTo(double x, double y, double z, double pitch, double yaw, int steps);

		int retronetwork$lerpSteps();
	}

	public static final class State {
		final ArrayDeque<double[]> queue = new ArrayDeque<>();
		int tick, lastOffer = -100;
		float interval = 5.0F;
		boolean playing;
		double cursor, speed;
	}

	private static final int STEPS = 2;
	private static final double SNAP_SQ = 4.0 * 4.0;

	private static boolean ridden(Entity vehicle) {
		return vehicle.world != null && vehicle.world.isRemote && vehicle.passenger instanceof ClientPlayerEntity
			&& Boolean.TRUE.equals(TrackingConfig.CLIENT.smoothRiddenVehicle);
	}

	/** Head of setPositionAndAnglesAvoidEntities: true when the position was queued (skip vanilla). */
	public static boolean offer(Entity vehicle, double x, double y, double z, double pitch, double yaw) {
		State s = ((Lerp) vehicle).retronetwork$ride();
		int gap = s.tick - s.lastOffer;
		s.lastOffer = s.tick;
		if (gap >= 0 && gap <= 10) s.interval = s.interval * 0.8F + gap * 0.2F;
		else s.interval = 5.0F;
		if (!ridden(vehicle) || s.interval > 1.6F) {
			stop(vehicle, s);
			return false;
		}
		double[] last = s.queue.isEmpty() ? new double[] {vehicle.x, vehicle.y, vehicle.z} : s.queue.peekLast();
		double dx = x - last[0], dy = y - last[1], dz = z - last[2];
		if (dx * dx + dy * dy + dz * dz > SNAP_SQ) {
			stop(vehicle, s);
			return false;
		}
		s.queue.add(new double[] {x, y, z, pitch, yaw});
		if (TRACE) com.periut.retronetwork.RetroNetwork.LOGGER.info(String.format("[VTRACE] offer %d %.4f %.4f %.4f", s.tick, x, y, z));
		return true;
	}

	/** Head of the vehicle's tick. */
	public static void tick(Entity vehicle) {
		Lerp lerp = (Lerp) vehicle;
		State s = lerp.retronetwork$ride();
		s.tick++;
		if (TRACE && vehicle.world != null && vehicle.world.isRemote && vehicle.passenger instanceof ClientPlayerEntity) {
			com.periut.retronetwork.RetroNetwork.LOGGER.info(String.format("[VTRACE] %d %.4f %.4f %.4f q=%d", s.tick, vehicle.x, vehicle.y, vehicle.z, s.queue.size()));
		}
		if (s.queue.isEmpty() && !s.playing) return;
		if (!ridden(vehicle)) {
			stop(vehicle, s);
			return;
		}
		int depth = TrackingConfig.val(TrackingConfig.CLIENT.riddenVehicleBuffer, 3);
		if (!s.playing) {
			if (s.queue.size() < depth) {
				// filling: hold where the last lerp left off rather than run the client's own physics
				if (lerp.retronetwork$lerpSteps() < 1) lerp.retronetwork$lerpTo(vehicle.x, vehicle.y, vehicle.z, vehicle.yaw, vehicle.pitch, 1);
				return;
			}
			s.playing = true;
			// the path starts where the vehicle is drawn now (vanilla's lerp left it behind the server)
			s.queue.addFirst(new double[] {vehicle.x, vehicle.y, vehicle.z, vehicle.yaw, vehicle.pitch});
			s.cursor = 0.0;
		}
		// Play the queue as a path at an even speed. A ridden vehicle is moved by its rider's movement packets
		// (vanilla ticks it in ServerPlayNetworkHandler, not in the world tick), so the per-tick positions the
		// server sends can hold two of its steps or none: replaying them one per tick would stutter. Instead
		// the speed is the path still queued divided by the buffer depth, eased, so playback stays about
		// `depth` ticks behind the newest position and moves evenly between them. The head is the last point
		// passed, the cursor the distance travelled past it.
		double left = -s.cursor;
		double[] prev = null;
		for (double[] q : s.queue) {
			if (prev != null) left += dist(prev, q);
			prev = q;
		}
		left = Math.max(0.0, left);
		s.speed = s.speed * 0.7 + left / depth * 0.3;
		s.cursor += Math.min(s.speed, left);
		double[] a = s.queue.peek();
		while (s.queue.size() > 1) {
			double[] b = s.queue.stream().skip(1).findFirst().get();
			double len = dist(a, b);
			if (s.cursor < len) {
				double t = s.cursor / len;
				lerp.retronetwork$lerpTo(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, b[3], b[4], STEPS);
				return;
			}
			s.cursor -= len;
			s.queue.poll();
			a = b;
		}
		s.cursor = 0.0; // caught up with the newest position
		lerp.retronetwork$lerpTo(a[0], a[1], a[2], a[3], a[4], STEPS);
	}

	private static double dist(double[] a, double[] b) {
		double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	/** Back to vanilla: whatever is still queued becomes one ordinary lerp to the newest position. */
	private static void stop(Entity vehicle, State s) {
		if (!s.queue.isEmpty()) {
			double[] p = s.queue.peekLast();
			((Lerp) vehicle).retronetwork$lerpTo(p[0], p[1], p[2], p[3], p[4], 5);
			s.queue.clear();
		}
		s.playing = false;
		s.cursor = 0.0;
		s.speed = 0.0;
	}

	/** {@code -Dretronetwork.tracking.vtrace}: log the ridden vehicle's position every tick ([VTRACE]). */
	private static final boolean TRACE = Boolean.getBoolean("retronetwork.tracking.vtrace");
}
