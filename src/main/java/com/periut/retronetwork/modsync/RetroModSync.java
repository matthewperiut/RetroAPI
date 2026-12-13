package com.periut.retronetwork.modsync;

import com.periut.retroapi.entrypoint.RetroModInitializer;

/** Mod packet traffic: block entity sync coalescing (server half in {@code server.ModSyncServer}). */
public final class RetroModSync implements RetroModInitializer {
	@Override
	public void initRetro() {
		ModSyncNet.register();
	}
}
