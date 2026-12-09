package com.periut.retrotweaks.feature.profiler;

import com.periut.retrotweaks.RetroTweaks;
import com.periut.retrotweaks.config.Config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.SingleplayerInteractionManager;
import net.minecraft.client.gui.screen.TitleScreen;

/**
 * Developer tool: an unattended fly-through that measures frame pacing. Runs only when the environment
 * variable {@code RETROTWEAKS_BENCH} is set, e.g. {@code on,view=1,secs=60,speed=0.5}:
 * {@code on}/{@code off} switches every System pacing option together, {@code view} is vanilla's render
 * distance index (0 far .. 3 tiny), {@code speed} is blocks per tick.
 *
 * <p>It creates a fresh world from a fixed seed, flies the player in a straight line over new terrain,
 * prints {@link FrameProfiler#summary()} and quits. The world it made is left in {@code saves/} under a
 * name starting with {@code bench-}.
 */
public final class Bench {

	private Bench() {}

	private static final String SPEC = spec();

	/** The environment variable, or the one line of {@code retrotweaks-bench.txt} in the game directory. */
	private static String spec() {
		String env = System.getenv("RETROTWEAKS_BENCH");
		if (env != null) {
			return env;
		}
		try {
			return java.nio.file.Files.readString(java.nio.file.Path.of("retrotweaks-bench.txt")).trim();
		} catch (java.io.IOException absent) {
			return null;
		}
	}
	public static final boolean ACTIVE = SPEC != null && !SPEC.isEmpty();

	private static int ticksInWorld;
	private static boolean started;
	private static int worlds;
	private static int titleTicks;

	private static double option(String key, double fallback) {
		for (String part : SPEC.split(",")) {
			if (part.startsWith(key + "=")) {
				return Double.parseDouble(part.substring(key.length() + 1));
			}
		}
		return fallback;
	}

	/** Called at the start of every client tick while a bench is active. */
	public static void tick(Minecraft minecraft) {
		if (minecraft.world == null) {
			if (worlds >= (int) option("worlds", 1) && titleTicks++ == (int) (option("hold", 0) * 20)) {
				RetroTweaks.LOGGER.info("[bench] done");
				minecraft.scheduleStop();
			}
			if (!started && minecraft.currentScreen instanceof TitleScreen) {
				started = true;
				boolean on = !SPEC.startsWith("off");
				Config.System system = Config.SYSTEM;
				system.threadedWorldGen = on;
				system.threadedLighting = on;
				system.chunkLoadAhead = on;
				system.offsetWorldTick = on;
				system.maxTicksPerFrame = on ? 2 : 10;
				system.pauseOnLostFocus = false;
				FrameProfiler.thresholdMillis = option("thresh", 25);
				FrameProfiler.traceLoads = true;
				if (option("autosave", -1) > 0) {
					system.autosaveInterval = (int) option("autosave", 30);
				}
				minecraft.options.viewDistance = (int) option("view", minecraft.options.viewDistance);
				RetroTweaks.LOGGER.info("[bench] {} -> pacing options {}, view {}", SPEC, on ? "ON" : "OFF", minecraft.options.viewDistance);
				minecraft.interactionManager = new SingleplayerInteractionManager(minecraft);
				minecraft.startGame("bench-" + System.currentTimeMillis(), "bench", 1234567L);
			}
			return;
		}
		if (minecraft.player == null) {
			return;
		}
		// An unfocused window would otherwise sit in the pause menu with the world stopped.
		if (minecraft.currentScreen != null) {
			minecraft.setScreen(null);
		}
		ticksInWorld++;
		int warmup = 100;
		if (ticksInWorld == warmup) {
			RetroTweaks.LOGGER.info("[bench] world entry\n{}\n load callers:{}", FrameProfiler.summary(), FrameProfiler.loadCallers());
		}
		if (ticksInWorld >= warmup) {
			minecraft.player.setPosition(minecraft.player.x + option("speed", 0.5), 100.0, minecraft.player.z);
			minecraft.player.velocityY = 0.0;
		}
		if (ticksInWorld == warmup + (int) (option("secs", 60) * 20)) {
			RetroTweaks.LOGGER.info("[bench] {}\n{}\n load callers:{}", SPEC, FrameProfiler.summary(), FrameProfiler.loadCallers());
			// worlds=N: quit to the title and start over in a new world, N times in all, then sit at the
			// title for hold= seconds so a heap dump can show what is still holding the old ones.
			minecraft.setWorld(null);
			minecraft.setScreen(new TitleScreen());
			ticksInWorld = 0;
			started = ++worlds >= (int) option("worlds", 1);
		}
	}
}
