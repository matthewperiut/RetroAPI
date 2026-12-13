package com.periut.retroapi.network.client;

import com.periut.retroapi.network.JoinTiming;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.TitleScreen;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Join-time benchmark, inert unless {@code -Dretroapi.joinBench=<joins>}: joins
 * {@code -Dretroapi.joinBench.server=host:port}, waits until playing plus a few seconds, leaves, and
 * repeats; then quits the game. Turns on {@link JoinTiming} so every join's stages are logged.
 */
public final class JoinBench {
	public static final boolean ACTIVE = System.getProperty("retroapi.joinBench") != null;
	private static final int JOINS = Integer.getInteger("retroapi.joinBench", 5);
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI/JoinBench");

	private static int stage, wait, joins;

	private JoinBench() {}

	public static void tick(Minecraft mc) {
		switch (stage) {
			case 0 -> {
				if (++wait > 40) {
					String[] a = System.getProperty("retroapi.joinBench.server", "localhost:25565").split(":");
					mc.setScreen(new ConnectScreen(mc, a[0], Integer.parseInt(a[1])));
					stage = 1;
					wait = 0;
				}
			}
			case 1 -> {
				if (mc.world != null && mc.world.isRemote && mc.player != null && mc.currentScreen == null) {
					if (++wait > 60) {
						joins++;
						LOGGER.info("[joinbench] join {} done", joins);
						if (mc.world != null) mc.world.disconnect();
						mc.setWorld(null);
						mc.setScreen(new TitleScreen());
						stage = joins >= JOINS ? 2 : 0;
						wait = 0;
					}
				} else if (++wait > 20 * 120) {
					LOGGER.error("[joinbench] never got into the world");
					stage = 2;
				}
			}
			case 2 -> {
				if (++wait > 20) {
					LOGGER.info("[joinbench] finished");
					stage = 3;
					mc.scheduleStop();
				}
			}
			default -> { }
		}
	}
}
