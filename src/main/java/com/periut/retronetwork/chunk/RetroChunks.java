package com.periut.retronetwork.chunk;

import com.periut.retroapi.entrypoint.RetroModInitializer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * RetroNetwork chunk streaming: nearest-first, paced, off-thread compressed chunk sends on the dedicated
 * server, and an optional client ack that bounds chunks in flight. See {@code docs/retronetwork-chunks.md}.
 */
public final class RetroChunks implements RetroModInitializer {

	public static final Logger LOGGER = LogManager.getLogger("RetroNetwork/Chunks");

	@Override
	public void initRetro() {
		ChunkChannels.init();
	}
}
