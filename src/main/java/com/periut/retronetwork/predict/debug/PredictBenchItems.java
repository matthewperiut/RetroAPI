package com.periut.retronetwork.predict.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.ItemEntity;

import java.util.Locale;

/**
 * Dropped item trace ({@code -Dretronetwork.predict.bench.suite=items}). Items are spawned the way blocks drop
 * them, in front of the player: by the server ({@code -Dretronetwork.predict.bench.items} on the server) in
 * multiplayer, by the bench itself in singleplayer. Kinds cycle: a leaf drop 5 blocks up, a broken block's drop
 * just above the ground, and a fast slide along it. Logged, keyed by wall time: {@code IT} per client tick,
 * {@code IP} per frame (what is drawn), {@code IS} per server tick; gaps are the bottom of the item's box minus
 * the top of the ground under it (negative: drawn inside the ground). Inert otherwise.
 */
public final class PredictBenchItems {

	private PredictBenchItems() {}

	private static int step, wait;

	static boolean tick(Minecraft mc) {
		if (PredictBenchFeel.SP && mc.currentScreen != null) mc.setScreen(null);
		mc.player.pitch = 30.0F;
		mc.player.yaw = 0.0F;
		wait++;
		switch (step) {
			case 0 -> {
				if (wait == 1 && !PredictBenchFeel.SP) PredictBench.findLand(mc);
				if (wait > 60) { step++; wait = 0; }
			}
			case 1 -> {
				if (PredictBenchFeel.SP) PredictBenchItemsWorld.worldTick(mc.world, mc.player, false);
				long ms = System.currentTimeMillis();
				for (Object o : mc.world.entities) {
					if (!(o instanceof ItemEntity it) || mc.player.getDistance(it) > 24) continue;
					PredictBench.log(String.format(Locale.ROOT, "IT %d %d %.4f %.4f %.4f %.4f %.4f %b %d", ms, it.id, it.x, it.y,
						it.boundingBox.minY - PredictBenchItemsWorld.ground(mc.world, it), it.trackedPosY / 32.0, it.velocityY, it.onGround, it.itemAge));
				}
				if (wait > PredictBenchItemsWorld.EVERY * PredictBenchItemsWorld.COUNT + PredictBenchItemsWorld.LIFE + 40) { step++; wait = 0; }
			}
			default -> { return wait > 20; }
		}
		return false;
	}

	public static void afterFrame(Minecraft mc, float d) {
		if (step != 1 || mc.world == null || mc.player == null) return;
		long us = System.nanoTime() / 1000L;
		for (Object o : mc.world.entities) {
			if (!(o instanceof ItemEntity it) || mc.player.getDistance(it) > 24) continue;
			double y = it.lastTickY + (it.y - it.lastTickY) * d;
			PredictBench.log(String.format(Locale.ROOT, "IP %d %d %.4f %.4f", us, it.id, y, y - (it.y - it.boundingBox.minY) - PredictBenchItemsWorld.ground(mc.world, it)));
		}
	}
}
