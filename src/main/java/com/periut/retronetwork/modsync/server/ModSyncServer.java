package com.periut.retronetwork.modsync.server;

import com.periut.retroapi.entrypoint.RetroServerModInitializer;
import com.periut.retroapi.register.blockentity.BlockEntitySyncHooks;

/** Dedicated server: installs the block entity sync queue. Flushed by {@code MinecraftServerModSyncMixin}. */
public final class ModSyncServer implements RetroServerModInitializer {
	@Override
	public void initRetroServer() {
		BlockEntitySyncHooks.serverQueue = BlockEntitySyncQueue::offer;
		BlockEntitySyncHooks.sentTo = BlockEntitySyncQueue::recordSent;
		BlockEntitySyncHooks.chunkResendQueue = be -> Boolean.TRUE.equals(com.periut.retronetwork.modsync.ModSyncConfig.SERVER.regionResends)
			&& BlockEntitySyncQueue.offer(be);
		BlockEntitySyncHooks.skipLightOnlyResends = () -> Boolean.TRUE.equals(com.periut.retronetwork.modsync.ModSyncConfig.SERVER.regionResends);
	}
}
