package com.periut.retroapi.registry.event;

import net.ornithemc.osl.core.api.events.Event;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

/**
 * Fired when something asks {@link com.periut.retroapi.registry.RetroRegistry} for a block or item by a name nobody
 * registered: a world, a server, a command. A mod that registers content only when it is needed does so here, and the
 * lookup then finds it. It can fire off the main thread, and more than once for one name.
 */
public final class UnknownIdCallback {

	@FunctionalInterface
	public interface Listener {
		void onUnknownId(NamespacedIdentifier id);
	}

	public static final Event<Listener> EVENT = Event.of(listeners -> id -> {
		for (Listener listener : listeners) {
			listener.onUnknownId(id);
		}
	});

	private UnknownIdCallback() {}
}
