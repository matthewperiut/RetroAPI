package com.periut.retronetwork.chunk.debug;

import com.periut.retronetwork.chunk.RetroChunks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screen.ConnectScreen;

import java.util.HashSet;
import java.util.Set;

/**
 * Scripted chunk streaming benchmark, inert unless {@code -Dretronetwork.chunkbench=<flight seconds>} is given.
 * Joins {@code -Dretronetwork.chunkbench.server=host:port}, logs (as {@code [RCHUNK] bench:} lines) the time to
 * get into the world, to the first chunk and until every chunk within radius 2, 5 and the server's view
 * distance ({@code -Dretronetwork.chunkbench.radius}, default 10) has arrived; then flies east at
 * {@code -Dretronetwork.chunkbench.speed} blocks per tick (default 1.0) at y 120 and logs how many chunks
 * around the player were still missing each tick; then hovers and logs how long the view takes to fill
 * again. Takes screenshots (to {@code screenshots/}) after the join, during the flight and at the end.
 */
public final class ChunkBench {

	private ChunkBench() {}

	public static final boolean ACTIVE = System.getProperty("retronetwork.chunkbench") != null;
	private static final int FLY_SECONDS = Integer.getInteger("retronetwork.chunkbench", 30);
	private static final int RADIUS = Integer.getInteger("retronetwork.chunkbench.radius", 10);
	/** Cruise height ({@code -Dretronetwork.chunkbench.y}); above the tallest terrain, or the server snaps the player back. */
	private static final double CRUISE_Y = Double.parseDouble(System.getProperty("retronetwork.chunkbench.y", "120"));
	private static final double SPEED = Double.parseDouble(System.getProperty("retronetwork.chunkbench.speed", "1.0"));

	private static final Set<Long> HAVE = new HashSet<>();
	private static int stage, wait;
	private static long tConnect, tFirst;
	private static final long[] FILLED = new long[3];
	// The server centres the view on (int) x >> 4, which is off by one for negative coordinates: check R-1.
	private static final int[] RADII = {2, 5, RADIUS - 1};
	private static double flyX, flyY, flyZ;
	private static int flyTicks;
	private static long missingNearSum, missingViewSum, ticksWithHole;
	private static int missingNearMax, missingViewMax;
	private static long lastTickNanos, maxTickGapNanos;
	private static long hoverStart;
	/** Frame times (ns) during the flight, from {@link #frame}. */
	private static long[] frames = new long[4096];
	private static int frameCount;
	private static long lastFrameNanos;
	private static int lightBacklogMax;

	/** Called at the start of every pass of the game loop; records frame times while flying. */
	public static void frame() {
		long now = System.nanoTime();
		if (stage == 4 && lastFrameNanos != 0) {
			if (frameCount == frames.length) frames = java.util.Arrays.copyOf(frames, frameCount * 2);
			frames[frameCount++] = now - lastFrameNanos;
		}
		lastFrameNanos = now;
	}

	private static String frameStats() {
		if (frameCount == 0) return "no frames";
		long[] f = java.util.Arrays.copyOf(frames, frameCount);
		java.util.Arrays.sort(f);
		int over50 = 0;
		for (long x : f) if (x > 50_000_000L) over50++;
		return String.format("%d frames, p50 %.1f ms, p99 %.1f ms, max %.1f ms, %d over 50 ms, light backlog max %d", f.length, f[f.length / 2] / 1e6,
			f[Math.min(f.length - 1, (int) (f.length * 0.99))] / 1e6, f[f.length - 1] / 1e6, over50, lightBacklogMax);
	}

	private static long key(int x, int z) {
		return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
	}

	public static void chunkArrived(int x, int z) {
		if (tFirst == 0 && tConnect != 0) tFirst = System.nanoTime();
		HAVE.add(key(x, z));
	}

	public static void chunkUnloaded(int x, int z) {
		HAVE.remove(key(x, z));
	}

	private static int missing(int cx, int cz, int r) {
		int n = 0;
		for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) if (!HAVE.contains(key(x, z))) n++;
		return n;
	}

	private static long ms(long since) {
		return (System.nanoTime() - since) / 1_000_000;
	}

	private static void log(String s, Object... args) {
		RetroChunks.LOGGER.info("[RCHUNK] bench: " + s, args);
	}

	private static void shot(Minecraft mc, String what) {
		String result = Screenshot.take(Minecraft.getRunDirectory(), mc.displayWidth, mc.displayHeight);
		log("screenshot {}: {}", what, result);
	}

	public static void tick(Minecraft mc) {
		if (stage >= 2 && stage < 9 && (mc.player == null || mc.world == null)) {
			log("lost the world at stage {}", stage);
			stage = 9;
		}
		switch (stage) {
			case 0 -> {
				if (++wait > 40) {
					String[] a = System.getProperty("retronetwork.chunkbench.server", "localhost:25565").split(":");
					HAVE.clear();
					tConnect = System.nanoTime();
					mc.setScreen(new ConnectScreen(mc, a[0], Integer.parseInt(a[1])));
					stage = 1;
					wait = 0;
				}
			}
			case 1 -> {
				if (mc.world == null || !mc.world.isRemote || mc.player == null || mc.currentScreen != null) {
					if (++wait > 20 * 180) {
						log("never got into the world");
						stage = 9;
					}
					return;
				}
				log("in world (terrain screen closed) after {} ms", ms(tConnect));
				stage = 2;
				wait = 0;
			}
			case 2 -> {
				if (!checkFilled(mc, tConnect, "join") && ++wait < 20 * 120) return;
				if (wait >= 20 * 120) log("join: view never filled, {} missing", missing(cx(mc), cz(mc), RADIUS));
				stage = 3;
				wait = 0;
			}
			case 3 -> {
				// Give the renderer time to mesh what arrived, then fly.
				if (++wait == 60) shot(mc, "joined");
				if (wait < 80) return;
				flyX = mc.player.x;
				flyZ = mc.player.z;
				flyY = mc.player.y;
				stage = 7;
				wait = 0;
			}
			case 7 -> {
				// Climb to cruise height slowly (the server kicks for more than 10 blocks per packet).
				flyY = Math.min(CRUISE_Y, flyY + 0.8);
				hold(mc);
				if (flyY < CRUISE_Y) return;
				lastTickNanos = System.nanoTime();
				stage = 4;
			}
			case 4 -> {
				long now = System.nanoTime();
				maxTickGapNanos = Math.max(maxTickGapNanos, now - lastTickNanos);
				lastTickNanos = now;
				flyX += SPEED;
				hold(mc);
				int near = missing(cx(mc), cz(mc), 2);
				int view = missing(cx(mc), cz(mc), RADIUS - 1);
				missingNearSum += near;
				missingViewSum += view;
				missingNearMax = Math.max(missingNearMax, near);
				missingViewMax = Math.max(missingViewMax, view);
				if (near > 0) ticksWithHole++;
				if (mc.world instanceof com.periut.retrotweaks.feature.threading.LightQueue q) lightBacklogMax = Math.max(lightBacklogMax, q.retrotweaks$lightBacklog());
				flyTicks++;
				if (flyTicks == FLY_SECONDS * 10) shot(mc, "flying");
				if (flyTicks % 100 == 0) log("fly t={}s near-missing {} view-missing {}", flyTicks / 20, near, view);
				if (flyTicks >= FLY_SECONDS * 20) {
					log("flight {} s at {} b/s: missing within r2 avg {} max {} ({}% of ticks had a hole), within r{} avg {} max {}, max client tick gap {} ms, {} server corrections",
						FLY_SECONDS, String.format("%.0f", SPEED * 20), String.format("%.2f", missingNearSum / (double) flyTicks), missingNearMax,
						String.format("%.1f", 100.0 * ticksWithHole / flyTicks), RADIUS - 1,
						String.format("%.1f", missingViewSum / (double) flyTicks), missingViewMax, maxTickGapNanos / 1_000_000, corrections);
					log("flight frames: {}", frameStats());
					shot(mc, "flight-end");
					hoverStart = System.nanoTime();
					FILLED[0] = FILLED[1] = FILLED[2] = 0;
					stage = 5;
					wait = 0;
				}
			}
			case 5 -> {
				hold(mc);
				if (!checkFilled(mc, hoverStart, "after flight") && ++wait < 20 * 60) return;
				stage = 6;
				wait = 0;
			}
			case 6 -> {
				hold(mc);
				if (++wait == 60) shot(mc, "settled");
				if (wait < 80) return;
				log("done");
				stage = 9;
			}
			case 9 -> {
				stage = 10;
				mc.scheduleStop();
			}
			default -> { }
		}
	}

	private static int corrections;
	private static double setX, setY, setZ;
	private static boolean held;

	private static void hold(Minecraft mc) {
		// The server silently puts a player back when its move from the last accepted position runs into a
		// block (a tree over the spawn point during the climb). Take its position, step aside and go on.
		if (held && (Math.abs(mc.player.x - setX) > 0.9 || Math.abs(mc.player.z - setZ) > 0.9 || Math.abs(mc.player.y - setY) > 1.5)) {
			corrections++;
			flyX = mc.player.x;
			flyY = mc.player.y;
			flyZ = mc.player.z + 1.0;
		}
		held = true;
		setX = flyX;
		setY = flyY;
		setZ = flyZ;
		mc.player.setPosition(flyX, flyY, flyZ);
		mc.player.velocityX = mc.player.velocityY = mc.player.velocityZ = 0;
		mc.player.yaw = -90.0F;
		mc.player.pitch = 50.0F;
	}

	private static int cx(Minecraft mc) {
		return (int) Math.floor(mc.player.x) >> 4;
	}

	private static int cz(Minecraft mc) {
		return (int) Math.floor(mc.player.z) >> 4;
	}

	/** Logs the first time radius 2, 5 and the view distance are complete; true once all three are. */
	private static boolean checkFilled(Minecraft mc, long since, String what) {
		boolean all = true;
		for (int i = 0; i < RADII.length; i++) {
			if (FILLED[i] != 0) continue;
			if (missing(cx(mc), cz(mc), RADII[i]) == 0) {
				FILLED[i] = System.nanoTime();
				if (i == 0 && tFirst != 0 && since == tConnect) log("first chunk arrived {} ms after connecting", (tFirst - tConnect) / 1_000_000);
				log("{}: radius {} complete after {} ms ({} chunks held)", what, RADII[i], (FILLED[i] - since) / 1_000_000, HAVE.size());
			} else {
				all = false;
			}
		}
		return all;
	}
}
