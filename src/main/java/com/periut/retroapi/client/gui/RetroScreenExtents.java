package com.periut.retroapi.client.gui;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.ToIntFunction;
import net.minecraft.client.gui.screen.Screen;

/**
 * Room a mod draws in outside a screen's background, so other overlays can stay clear of it: a backpack
 * panel sliding out to the left of the inventory tells NEI how far its buttons may reach.
 */
public final class RetroScreenExtents {
	private static final List<ToIntFunction<Screen>> LEFT = new CopyOnWriteArrayList<>();

	private RetroScreenExtents() {
	}

	/** Registers how many pixels left of the background this mod uses on a screen (0 for none). */
	public static void registerLeft(ToIntFunction<Screen> extraLeft) {
		LEFT.add(extraLeft);
	}

	/** The widest room any mod uses left of this screen's background. */
	public static int extraLeft(Screen screen) {
		int max = 0;
		for (ToIntFunction<Screen> f : LEFT) {
			max = Math.max(max, f.applyAsInt(screen));
		}
		return max;
	}
}
