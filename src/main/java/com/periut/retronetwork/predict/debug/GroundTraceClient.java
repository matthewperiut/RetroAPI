package com.periut.retronetwork.predict.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;

/** Client half of {@link GroundTrace}: joins, summons chickens on the ground and in the air, logs, quits. */
public final class GroundTraceClient {

	private GroundTraceClient() {}

	private static int stage, wait;

	public static void tick(Minecraft mc) {
		switch (stage) {
			case 0 -> {
				if (++wait < 40) return;
				if ("sp".equals(GroundTrace.TARGET)) {
					mc.interactionManager = new net.minecraft.client.SingleplayerInteractionManager(mc);
					mc.startGame("gtrace", "gtrace", 4242L);
				} else {
					String[] a = GroundTrace.TARGET.split(":");
					mc.setScreen(new ConnectScreen(mc, a[0], Integer.parseInt(a[1])));
				}
				stage = 1;
				wait = 0;
			}
			case 1 -> {
				if (mc.world != null && mc.player != null && ++wait > 140) { stage = 2; wait = 0; }
			}
			case 2 -> {
				if (mc.world == null || mc.player == null) { stage = 3; return; }
				// singleplayer pauses behind the pause menu Xvfb opens (no focus)
				if ("sp".equals(GroundTrace.TARGET) && mc.currentScreen != null) mc.setScreen(null);
				int t = wait++;
				double x = mc.player.x, z = mc.player.z;
				int y = MathHelper.floor(mc.player.boundingBox.minY);
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						mc.player.sendChatMessage(String.format(Locale.ROOT, "/summon Chicken %.1f %d %.1f", x + 3 - 2 * i, y, z + 3));
					}
				}
				if (t % 150 == 20) {
					mc.player.sendChatMessage(String.format(Locale.ROOT, "/summon Chicken %.1f %d %.1f", x - 3, y + 12, z - 3));
				}
				if (t > 20) GroundTrace.log("C", mc.world);
				if (t > 900) { stage = 3; System.exit(0); }
			}
			default -> { }
		}
	}
}
