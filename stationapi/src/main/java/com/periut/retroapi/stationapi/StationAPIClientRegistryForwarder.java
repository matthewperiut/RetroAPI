package com.periut.retroapi.stationapi;

import com.periut.retroapi.entity.client.RetroEntityRenderers;
import com.periut.retroapi.register.block.RetroTextures;
import net.mine_diver.unsafeevents.listener.EventListener;
import net.modificationstation.stationapi.api.client.event.render.entity.EntityRendererRegisterEvent;
import net.modificationstation.stationapi.api.client.event.texture.TextureRegisterEvent;
import net.modificationstation.stationapi.api.mod.entrypoint.Entrypoint;
import net.modificationstation.stationapi.api.mod.entrypoint.EventBusPolicy;

/**
 * The client half of {@link StationAPIRegistryForwarder}, on StationAPI's client event bus. These two used to
 * be in the common entrypoint, where a dedicated server crashed in preLaunch: the bus reads every listener's
 * signature, and {@code TextureRegisterEvent} does not exist on a server.
 */
@Entrypoint(eventBus = @EventBusPolicy(registerInstance = true))
public class StationAPIClientRegistryForwarder {

	@EventListener
	public void registerTextures(TextureRegisterEvent event) {
		RetroTextures.resolveStationAPITextures();
	}

	/**
	 * Bridges RetroAPI's modded entity renderers into StationAPI's renderer registration. RetroAPI's own
	 * EntityRenderDispatcher @Redirect is disabled under StationAPI (two configs must not both rewrite the
	 * dispatcher ctor), so renderers registered flat via RetroEntityRenderers are forwarded into the
	 * dispatcher map through StationAPI's EntityRendererRegisterEvent - exactly one renderer redirect stays
	 * live (StationAPI's).
	 */
	@EventListener
	public void registerEntityRenderers(EntityRendererRegisterEvent event) {
		RetroEntityRenderers.forEach(event::register);
	}
}
