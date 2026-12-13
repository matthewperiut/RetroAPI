package com.periut.retroapi.client;

import net.minecraft.client.gui.screen.Screen;

/** Mouse buttons held when {@link #screen} opened; their events are swallowed until each is released once. */
public final class HeldButtons {
	private HeldButtons() {}

	public static Screen screen;
	public static int mask;
	public static boolean fromWorld;
}
