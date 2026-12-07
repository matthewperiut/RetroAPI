package com.periut.retroapi.minecart.client;

import com.periut.retroapi.entity.client.RetroEntityRenderers;
import com.periut.retroapi.minecart.RetroMinecart;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.MinecartEntityRenderer;

/**
 * Client-only. A {@link RetroMinecart} with no renderer registered already draws as a vanilla minecart
 * (the dispatcher falls back to the superclass renderer), so this is only needed for a custom look.
 * Thin wrapper over {@link RetroEntityRenderers}; call from the client entrypoint.
 */
public final class RetroMinecartRenderers {
	private RetroMinecartRenderers() {}

	public static void register(Class<? extends RetroMinecart> cartClass, EntityRenderer<? extends RetroMinecart> renderer) {
		RetroEntityRenderers.register(cartClass, renderer);
	}

	/** Explicit vanilla minecart look. */
	public static void registerDefault(Class<? extends RetroMinecart> cartClass) {
		RetroEntityRenderers.register(cartClass, new MinecartEntityRenderer());
	}
}
