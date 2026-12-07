package com.periut.retroapi.event;

import net.minecraft.world.World;

/**
 * Fired once per tick of every authoritative world (a world with {@code isRemote == false}), after
 * the world has ticked. That is each dimension of a dedicated server, and the singleplayer world
 * (Beta has no integrated server: in singleplayer the client ticks the world itself). It never fires
 * for a multiplayer client's world. Replaces {@code ModLoader.setInGameHook} / {@code ITickHandler}
 * for game logic.
 */
@FunctionalInterface
public interface ServerTick {
	Event<ServerTick> EVENT = EventFactory.createArrayBacked(ServerTick.class, listeners -> world -> {
		for (ServerTick listener : listeners) {
			listener.onWorldTick(world);
		}
	});

	void onWorldTick(World world);
}
