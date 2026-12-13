package com.periut.retronetwork.sync;

import com.periut.retroapi.entrypoint.RetroModInitializer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * RetroNetwork sync: keeps the server's checks of player moves and window clicks from rejecting what an
 * honest client did.
 */
public final class RetroSync implements RetroModInitializer {

	public static final Logger LOGGER = LogManager.getLogger("RetroNetwork/Sync");

	@Override
	public void initRetro() {
		SyncChannels.init();
	}
}
