package com.periut.retrotweaks.feature.hud;

/**
 * Where the HUD-position editor's movable control panel currently sits, and whether it is
 * minimised.
 *
 * <p>Pure UI chrome, not a setting: never written to {@code retrotweaks.json}, reset every launch.
 * Static rather than instance fields on {@code ConfigScreen} because a new {@code ConfigScreen} is
 * built every time the player navigates between the six HUD-element subsections, which share one
 * panel position.
 */
public final class HudPanelState {

	private HudPanelState() {}

	/** -1 means "not yet placed"; {@code ConfigScreen} picks a default corner the first time it lays
	 *  the panel out and never sees -1 again for the rest of this game session. */
	public static volatile int x = -1;
	public static volatile int y = -1;
	public static volatile boolean minimized = false;
}
