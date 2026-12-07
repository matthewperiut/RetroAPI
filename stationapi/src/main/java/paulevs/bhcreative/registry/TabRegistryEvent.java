package paulevs.bhcreative.registry;

import net.mine_diver.unsafeevents.Event;
import paulevs.bhcreative.api.CreativeTab;

/**
 * Posted on StationAPI's event bus once the client has started, as BHCreative did; listeners come from
 * the {@code bhcreative:event_bus} entrypoint. Provided by RetroAPI.
 */
public class TabRegistryEvent extends Event {
	public void register(CreativeTab tab) {
		TabRegistry.register(tab.getID(), tab);
	}
}
