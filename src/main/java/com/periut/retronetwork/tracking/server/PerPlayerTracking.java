package com.periut.retronetwork.tracking.server;

import com.periut.retronetwork.RetroNetwork;
import com.periut.retronetwork.tracking.TrackingConfig;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityMoveRelativeS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityRotateAndMoveRelativeS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityRotateS2CPacket;
import net.minecraft.util.math.MathHelper;

import java.util.Map;
import java.util.Set;

/**
 * Per-watcher entity position reports. Vanilla's tracker entry keeps one last-sent position and sends every
 * watcher the same relative move from it, so every watcher must get every update. Here each watcher has its
 * own base (what its client believes, {@code trackedPosX/Y/Z}), set when the entity is spawned for it and
 * advanced by exactly what it is sent, so a watcher can skip updates: the next one is relative to its own
 * base, or absolute when the gap no longer fits a byte. Same packets as vanilla, so vanilla clients work.
 *
 * <p>Runs at vanilla's update ticks only (every {@code trackingFrequency} ticks), replacing the position
 * packet vanilla would have sent to all watchers. Velocity, metadata and spawn packets are unchanged.
 */
public final class PerPlayerTracking {

	private PerPlayerTracking() {}

	/** Base slots: x, y, z (1/32 block), yaw, pitch (1/256 turn), tick last sent, tick of last absolute, and 1
	 *  when the last update said "not moving" (a zero move), so a client extrapolating motion sees it stop. */
	private static final int X = 0, Y = 1, Z = 2, YAW = 3, PITCH = 4, LAST = 5, ABS = 6, STILL = 7;
	/** A watcher past the near radius gets a still entity's position at least this often. */
	private static final int REFRESH = 60;
	/** As vanilla: an absolute position now and then, whatever the deltas. */
	private static final int ABSOLUTE = 400;

	/** Duck interface on EntityTrackerEntry. */
	public interface Entry {
		Map<ServerPlayerEntity, int[]> retronetwork$bases();
	}

	/** Whether this entity's position packets go through {@link #send}. Players keep vanilla tracking. */
	public static boolean handles(Entity entity) {
		return Boolean.TRUE.equals(TrackingConfig.SERVER.perPlayer) && !(entity instanceof PlayerEntity);
	}

	/** Tracking interval for a vehicle: per tick while a player rides it. */
	public static int vehicleInterval(Entity entity, int vanilla) {
		if (!(entity instanceof MinecartEntity) && !(entity instanceof BoatEntity)) return vanilla;
		Integer ridden = TrackingConfig.SERVER.riddenVehicleInterval;
		if (ridden == null || ridden < 1 || !(entity.passenger instanceof PlayerEntity)) return vanilla;
		return Math.min(vanilla, ridden);
	}

	/** The entity was just spawned for {@code player} at its current position. */
	public static void onSpawn(Map<ServerPlayerEntity, int[]> bases, ServerPlayerEntity player, Entity e, int tick) {
		bases.put(player, new int[] {
			MathHelper.floor(e.x * 32.0), MathHelper.floor(e.y * 32.0), MathHelper.floor(e.z * 32.0),
			(int) (e.yaw * 256.0F / 360.0F), (int) (e.pitch * 256.0F / 360.0F), tick, tick, 0});
	}

	private static final int TEST_NEAR = Integer.getInteger("retronetwork.tracking.nearInterval", 0);

	/**
	 * Seam for a faster near tier (the every-tick near-mob setting lives with client feel in
	 * {@code predict}, which sets this at startup): ticks between updates to watchers inside the Near Radius,
	 * given the entity and its vanilla (or ridden vehicle) interval. Returning less than that makes the entry run
	 * its update block every tick (velocity and metadata checks too) while mid and far watchers keep their
	 * tiers; each watcher's base keeps the relative moves exact whatever the mix. Players are never asked.
	 * Default: vanilla, or {@code -Dretronetwork.tracking.nearInterval=<ticks>} for tests. Server thread only.
	 */
	public static java.util.function.ToIntBiFunction<Entity, Integer> nearInterval = (e, vanilla) ->
		TEST_NEAR < 1 || !(e instanceof net.minecraft.entity.LivingEntity) ? vanilla : Math.min(TEST_NEAR, vanilla);

	/**
	 * Rotation change (1/256 turn) that is sent to a watcher on the faster near tier; vanilla's 8 (11.25 degrees)
	 * elsewhere. Set at startup by {@code predict} with the every-tick near-mob setting (modern's tolerance is 1).
	 */
	public static int nearTurn = 8;

	/**
	 * At an update tick of the entry ({@code tick % trackingFrequency == 0}), instead of vanilla's shared position
	 * packet. {@code frequency} is the entry's vanilla (or ridden vehicle) interval, {@code near} the interval
	 * for watchers inside the near radius (at most {@code frequency}).
	 */
	public static void send(Map<ServerPlayerEntity, int[]> bases, Set<ServerPlayerEntity> listeners, Entity e, int tick, int frequency, int near0) {
		if (bases.size() > listeners.size()) bases.keySet().retainAll(listeners);
		int x = MathHelper.floor(e.x * 32.0), y = MathHelper.floor(e.y * 32.0), z = MathHelper.floor(e.z * 32.0);
		int yaw = MathHelper.floor(e.yaw * 256.0F / 360.0F), pitch = MathHelper.floor(e.pitch * 256.0F / 360.0F);
		TrackingConfig.Server c = TrackingConfig.SERVER;
		boolean tiers = Boolean.TRUE.equals(c.tiers);
		for (ServerPlayerEntity p : listeners) {
			int[] b = bases.get(p);
			if (b == null) {
				// spawned before this entry was watched (cannot happen through updateListener): resync absolutely
				b = new int[] {x, y, z, yaw, pitch, tick - ABSOLUTE, tick - ABSOLUTE - 1, 0};
				bases.put(p, b);
			}
			int since = tick - b[LAST];
			boolean near = true;
			if (tiers || near0 < frequency) {
				int interval = tiers ? interval(p.getSquaredDistance(e), frequency, near0, c) : near0;
				if (since < interval) {
					skipped++;
					continue;
				}
				near = interval <= frequency;
			}
			int dx = x - b[X], dy = y - b[Y], dz = z - b[Z];
			boolean moved = dx != 0 || dy != 0 || dz != 0;
			int turn = near && near0 < frequency ? nearTurn : 8;
			boolean turned = Math.abs(yaw - b[YAW]) >= turn || Math.abs(pitch - b[PITCH]) >= turn;
			if (!near && !moved && !turned && b[STILL] == 1 && since < REFRESH) {
				skipped++;
				continue;
			}
			Packet packet;
			if (dx < -128 || dx >= 128 || dy < -128 || dy >= 128 || dz < -128 || dz >= 128 || tick - b[ABS] > ABSOLUTE) {
				packet = new EntityPositionS2CPacket(e.id, x, y, z, (byte) yaw, (byte) pitch);
				b[YAW] = yaw;
				b[PITCH] = pitch;
				b[ABS] = tick;
				absolute++;
			} else if (turned) {
				packet = moved || near
					? new EntityRotateAndMoveRelativeS2CPacket(e.id, (byte) dx, (byte) dy, (byte) dz, (byte) yaw, (byte) pitch)
					: new EntityRotateS2CPacket(e.id, (byte) yaw, (byte) pitch);
				b[YAW] = yaw;
				b[PITCH] = pitch;
			} else {
				// near watchers get vanilla's every-interval move, still or not: it re-anchors a client copy
				// that its own physics or a push moved
				packet = new EntityMoveRelativeS2CPacket(e.id, (byte) dx, (byte) dy, (byte) dz);
			}
			b[X] = x;
			b[Y] = y;
			b[Z] = z;
			b[LAST] = tick;
			b[STILL] = moved ? 0 : 1;
			sent++;
			p.networkHandler.sendPacket(packet);
		}
	}

	private static int interval(double distSq, int frequency, int near, TrackingConfig.Server c) {
		double n = TrackingConfig.val(c.nearRadius, 32);
		if (distSq <= n * n) return near;
		double m = Math.max(n, TrackingConfig.val(c.midRadius, 64));
		int t = distSq <= m * m ? TrackingConfig.val(c.midInterval, 6) : TrackingConfig.val(c.farInterval, 9);
		return Math.max(frequency, t);
	}

	// ---- debug: convergence dump ---------------------------------------------------------------------------

	/** {@code -Dretronetwork.tracking.dump=<file>}: every entity's server position, at each world time a
	 *  time packet will carry next, so a test client can compare what it was told at that packet. */
	public static final String DUMP = System.getProperty("retronetwork.tracking.dump");
	private static java.io.PrintWriter dumpOut;

	public static void dump(net.minecraft.server.MinecraftServer server, Set<net.minecraft.server.entity.EntityTrackerEntry> entries) {
		int ticks = ((com.periut.retronetwork.tracking.mixin.server.MinecraftServerTicksAccessor) server).retronetwork$getTicks();
		if ((ticks + 1) % 20 != 0) return;
		try {
			if (dumpOut == null) dumpOut = new java.io.PrintWriter(new java.io.FileWriter(DUMP, true));
			long time = server.getWorld(0).getTime();
			StringBuilder sb = new StringBuilder();
			for (net.minecraft.server.entity.EntityTrackerEntry entry : entries) {
				Entity e = entry.currentTrackedEntity;
				sb.append("D ").append(time).append(' ').append(e.id).append(' ')
					.append(MathHelper.floor(e.x * 32.0)).append(' ').append(MathHelper.floor(e.y * 32.0)).append(' ')
					.append(MathHelper.floor(e.z * 32.0)).append(' ').append(e instanceof PlayerEntity ? "Player" : String.valueOf(net.minecraft.entity.EntityRegistry.getId(e))).append('\n');
			}
			dumpOut.print(sb);
			dumpOut.flush();
		} catch (java.io.IOException ignored) {
		}
	}

	// ---- stats ---------------------------------------------------------------------------------------------

	private static long sent, skipped, absolute, statStart;

	/** From each tracker tick: logs the counts every 10 seconds when Tracking Stats Log is on. */
	public static void tickStats() {
		if (!Boolean.TRUE.equals(TrackingConfig.SERVER.log)) return;
		long now = System.currentTimeMillis();
		if (statStart == 0) statStart = now;
		if (now - statStart < 10_000) return;
		RetroNetwork.LOGGER.info("[TRACK] per 10s: sent={} skipped={} absolute={}", sent, skipped, absolute);
		statStart = now;
		sent = skipped = absolute = 0;
	}
}
