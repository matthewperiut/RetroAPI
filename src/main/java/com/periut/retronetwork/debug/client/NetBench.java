package com.periut.retronetwork.debug.client;

import com.periut.retronetwork.RetroNetwork;
import com.periut.retronetwork.debug.NetTrace;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

import java.util.HashSet;
import java.util.Set;

/**
 * Scripted latency benchmark, inert unless {@code -Dretronetwork.bench=<cycles>} is given. Joins
 * {@code -Dretronetwork.bench.server=host:port}, then repeats: dig a ground block next to the player, drop
 * one item from the hotbar, hit the nearest other player. Every step is logged through {@link NetTrace}
 * (forced on), so the {@code [RNET]} lines of this client and the server give the per-stage timings.
 * {@code -Dretronetwork.bench.role=passive} only joins and stands still (a target for the hits).
 *
 * <p>Real mouse/keyboard input is polled in {@code Minecraft.tick}, so a real click waits up to one more
 * tick than the scripted actions here, which run in the tick itself.
 */
public final class NetBench {

	private NetBench() {}

	public static final boolean ACTIVE = System.getProperty("retronetwork.bench") != null;
	private static final int CYCLES = Integer.getInteger("retronetwork.bench", 10);
	private static final boolean PASSIVE = "passive".equals(System.getProperty("retronetwork.bench.role"));
	private static final int GAP = Integer.getInteger("retronetwork.bench.gap", 30);

	private static int stage, wait, cycle, step, digX, digY, digZ, digTicks;
	private static final Set<Long> tried = new HashSet<>();

	public static boolean digging() {
		return digTicks > 0;
	}

	public static void tick(Minecraft mc) {
		NetTrace.enabled = true;
		switch (stage) {
			case 0 -> {
				if (++wait > 40) {
					String[] a = System.getProperty("retronetwork.bench.server", "localhost:25565").split(":");
					mc.setScreen(new ConnectScreen(mc, a[0], Integer.parseInt(a[1])));
					stage = 1;
					wait = 0;
				}
			}
			case 1 -> {
				if (mc.world != null && mc.world.isRemote && mc.player != null) {
					if (++wait > 100) {
						RetroNetwork.LOGGER.info("[RNET] bench: joined, {} cycles{}", CYCLES, PASSIVE ? " (passive)" : "");
						stage = 2;
						wait = 0;
					}
				} else if (++wait > 20 * 120) {
					RetroNetwork.LOGGER.error("[RNET] bench: never got into the world");
					stage = 4;
				}
			}
			case 2 -> {
				if (mc.world == null) { stage = 4; return; }
				com.periut.retronetwork.stats.client.StatsClient.poll();
				if (PASSIVE) {
					// Stays until the server goes away (stage 4 above), or ten minutes.
					if (++wait > 20 * 600) stage = 3;
					return;
				}
				if (digTicks > 0) { continueDig(mc); return; }
				if (++wait < GAP) return;
				wait = 0;
				switch (step++ % 3) {
					case 0 -> startDig(mc);
					case 1 -> drop(mc);
					default -> { hit(mc); if (++cycle >= CYCLES) stage = 3; }
				}
			}
			case 3 -> {
				if (++wait > 60) {
					RetroNetwork.LOGGER.info("[RNET] bench: done");
					startExitWatchdog();
					if (mc.world != null) mc.world.disconnect();
					mc.setWorld(null);
					mc.setScreen(new net.minecraft.client.gui.screen.TitleScreen());
					stage = 4;
					wait = 0;
				}
			}
			case 4 -> {
				if (++wait > 20) {
					stage = 5;
					startExitWatchdog();
					mc.scheduleStop();
				}
			}
			default -> { }
		}
	}

	private static boolean watchdog;

	/** Headless runs: do not let a lingering non-daemon thread keep the JVM up after the benchmark. */
	private static void startExitWatchdog() {
		if (watchdog) return;
		watchdog = true;
		Thread halt = new Thread(() -> {
			try { Thread.sleep(20000); } catch (InterruptedException ignored) { }
			Runtime.getRuntime().halt(0);
		}, "RetroNetwork bench exit");
		halt.setDaemon(true);
		halt.start();
	}

	private static void startDig(Minecraft mc) {
		int px = MathHelper.floor(mc.player.x), pz = MathHelper.floor(mc.player.z);
		int y = MathHelper.floor(mc.player.boundingBox.minY) - 1;
		for (int r = 2; r <= 3; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
					int x = px + dx, z = pz + dz;
					long key = ((long) x << 40) ^ ((long) y << 20) ^ z;
					int id = mc.world.getBlockId(x, y, z);
					if (tried.contains(key) || id == 0 || id == Block.BEDROCK.id || (id >= 8 && id <= 11)) continue;
					tried.add(key);
					digX = x; digY = y; digZ = z;
					digTicks = 1;
					NetTrace.log("IN", false, "dig-start @" + x + "," + y + "," + z + " id=" + id);
					mc.interactionManager.attackBlock(x, y, z, 1);
					return;
				}
			}
		}
		RetroNetwork.LOGGER.warn("[RNET] bench: no block left to dig");
	}

	private static void continueDig(Minecraft mc) {
		if (mc.world.getBlockId(digX, digY, digZ) == 0 || ++digTicks > 200) {
			digTicks = 0;
			return;
		}
		mc.interactionManager.processBlockBreakingAction(digX, digY, digZ, 1);
		if (mc.world.getBlockId(digX, digY, digZ) == 0) {
			NetTrace.log("IN", false, "dig-done @" + digX + "," + digY + "," + digZ);
			digTicks = 0;
		}
	}

	private static void drop(Minecraft mc) {
		for (int slot = 0; slot < 9; slot++) {
			if (mc.player.inventory.main[slot] != null) {
				mc.player.inventory.selectedSlot = slot;
				NetTrace.log("IN", false, "drop slot=" + slot);
				mc.player.dropSelectedItem();
				return;
			}
		}
		NetTrace.log("IN", false, "drop skipped: empty hotbar");
	}

	private static void hit(Minecraft mc) {
		Entity best = null;
		for (Entity entity : mc.world.entities) {
			if (entity instanceof PlayerEntity && entity != mc.player && mc.player.getDistance(entity) < 4.0F) {
				best = entity;
				break;
			}
		}
		if (best == null) {
			NetTrace.log("IN", false, "hit skipped: nobody in reach");
			return;
		}
		NetTrace.log("IN", false, "hit t" + best.id);
		mc.interactionManager.attackEntity(mc.player, best);
	}
}
