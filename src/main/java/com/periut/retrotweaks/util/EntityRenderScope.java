package com.periut.retrotweaks.util;

/**
 * Set while {@code EntityRenderDispatcher.render(Entity, float)} draws a world entity, so the
 * "Improve Entity Darkening in Water" brightness change applies to how entities LOOK and nowhere
 * else: not the first-person hand, held item or underwater overlay (which also read the player's
 * {@code getBrightnessAtEyes}), and not mob AI such as daylight burning or spider hostility.
 * Client render thread only; plain counter so a nested render (a rider) stays inside the scope.
 */
public final class EntityRenderScope {
	private EntityRenderScope() {}

	public static int depth;

	public static boolean active() {
		return depth > 0;
	}
}
