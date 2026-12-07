package com.periut.retroapi.event.client;

import com.periut.retroapi.event.Event;
import com.periut.retroapi.event.EventFactory;
import net.minecraft.client.Minecraft;

/**
 * Fired on every key press (not release) that vanilla's input loop in {@code Minecraft.tick()}
 * reads, with the LWJGL key code. Vanilla only reads keys while no screen is open or the open screen
 * passes events through; check {@code minecraft.currentScreen} to tell the two apart. Replaces
 * {@code ModLoader.registerKey}/{@code BaseMod.keyboardEvent}: register the binding itself with OSL
 * keybinds ({@code KeybindRegistry.register}) and compare {@code keyCode} with its {@code code}.
 * Client only: register from the {@code retroapi-client} entrypoint.
 */
@FunctionalInterface
public interface KeyBind {
	Event<KeyBind> EVENT = EventFactory.createArrayBacked(KeyBind.class, listeners -> (minecraft, keyCode) -> {
		for (KeyBind listener : listeners) {
			listener.onKeyPressed(minecraft, keyCode);
		}
	});

	void onKeyPressed(Minecraft minecraft, int keyCode);
}
