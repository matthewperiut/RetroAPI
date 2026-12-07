package com.periut.retroapi.event.client;

import com.periut.retroapi.event.Event;
import com.periut.retroapi.event.EventFactory;
import net.minecraft.client.Minecraft;

/**
 * Fired once per client tick, at the end of {@code Minecraft.tick()}, whether or not a world is
 * loaded or a screen is open (check {@code minecraft.world} / {@code minecraft.currentScreen}).
 * Replaces {@code ModLoader.setInGameHook}/{@code setInGUIHook} for client-side work. Client only:
 * register from the {@code retroapi-client} entrypoint.
 */
@FunctionalInterface
public interface ClientTick {
	Event<ClientTick> EVENT = EventFactory.createArrayBacked(ClientTick.class, listeners -> minecraft -> {
		for (ClientTick listener : listeners) {
			listener.onClientTick(minecraft);
		}
	});

	void onClientTick(Minecraft minecraft);
}
