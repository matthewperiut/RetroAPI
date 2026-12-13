package com.periut.retronetwork.predict.debug;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.world.World;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Server half of the mod bench, inert unless {@code -Dretronetwork.predict.bench.feed=<class>:<energy>} is given:
 * every tick, each loaded block entity of that class gets {@code powerProvider.receiveEnergy(energy)} (a
 * BuildCraft machine powered without building engines for it), so the client bench can watch it work.
 */
public final class PredictBenchServer {

	private PredictBenchServer() {}

	private static final String FEED = System.getProperty("retronetwork.predict.bench.feed");
	public static final boolean ACTIVE = FEED != null;
	/** Combat bench: {@code -Dretronetwork.predict.bench.heal} keeps players above half health; also logs attacks. */
	public static final boolean HEAL = Boolean.getBoolean("retronetwork.predict.bench.heal");
	public static final boolean LOG_HITS = HEAL;

	public static void heal(List<ServerPlayerEntity> players) {
		for (ServerPlayerEntity p : players) {
			if (p.health > 0 && p.health < 10) p.health = 20;
		}
	}
	private static boolean broken;

	/** {@code -Dretronetwork.predict.bench.cost}: logs entity tracker time and entity packet bytes every 10 s. */
	public static final boolean COST = Boolean.getBoolean("retronetwork.predict.bench.cost");
	private static long trackerNanos, t0, windowStart, ticks;
	private static final int[] IDS = {28, 30, 31, 32, 33, 34, 40};
	private static final long[] LAST = new long[IDS.length];

	public static void trackerStart() {
		t0 = System.nanoTime();
	}

	public static void trackerEnd() {
		long now = System.nanoTime();
		trackerNanos += now - t0;
		ticks++;
		if (windowStart == 0) windowStart = now;
		if (now - windowStart < 10_000_000_000L) return;
		StringBuilder b = new StringBuilder();
		long total = 0;
		for (int i = 0; i < IDS.length; i++) {
			long v = net.minecraft.network.Connection.TOTAL_SEND_SIZE[IDS[i]] & 0xFFFFFFFFL;
			long d = v - LAST[i];
			LAST[i] = v;
			total += d;
			b.append(' ').append(IDS[i]).append('=').append(d);
		}
		System.out.printf(java.util.Locale.ROOT, "[PBENCH-S] cost tracker=%.3fms/tick entityBytes=%d/10s%s%n",
			trackerNanos / 1e6 / Math.max(1, ticks), total, b);
		trackerNanos = 0;
		ticks = 0;
		windowStart = now;
	}

	public static void tick(List<ServerPlayerEntity> players) {
		if (broken || players.isEmpty() || FEED == null) return;
		String[] f = FEED.split(":");
		int energy = f.length > 1 ? Integer.parseInt(f[1]) : 40;
		Map<World, Boolean> worlds = new IdentityHashMap<>();
		for (ServerPlayerEntity p : players) worlds.put(p.world, true);
		try {
			for (World w : worlds.keySet()) {
				for (BlockEntity be : w.blockEntities) {
					if (!be.getClass().getName().equals(f[0])) continue;
					Object provider = be.getClass().getField("powerProvider").get(be);
					provider.getClass().getMethod("receiveEnergy", int.class).invoke(provider, energy);
				}
			}
		} catch (ReflectiveOperationException | RuntimeException e) {
			broken = true;
			System.err.println("[PBENCH] feed failed: " + e);
		}
	}
}
