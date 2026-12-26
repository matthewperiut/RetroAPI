package com.periut.retroapi.registry.event;

import com.periut.retroapi.registry.IdMap;
import java.io.File;
import net.ornithemc.osl.core.api.events.Event;

/**
 * Fired when a world opens, before RetroAPI gives its content the numbers of that world. The map is the world's
 * {@code retroapi/id_map.dat} as read (empty for a new world): what a listener puts there is used and saved. For mods
 * whose content has numbers of its own.
 *
 * <p>Not fired under StationAPI, which assigns the numbers itself.
 */
public final class IdAssignCallback {

	@FunctionalInterface
	public interface Listener {
		void beforeAssign(File worldDir, IdMap idMap);
	}

	public static final Event<Listener> EVENT = Event.of(listeners -> (worldDir, idMap) -> {
		for (Listener listener : listeners) {
			listener.beforeAssign(worldDir, idMap);
		}
	});

	private IdAssignCallback() {}
}
