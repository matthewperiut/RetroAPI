package com.periut.retroapi.netsync.server;

import com.periut.retroapi.netsync.BlockEntityAutoSync;
import com.periut.retroapi.netsync.SyncOptions;
import com.periut.retroapi.register.blockentity.BlockEntitySyncServer;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.ServerWorld;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Finds changes in automatically synced block entities. Nothing tells the server that a mod changed a field, so
 * each one with a watcher is written every few ticks and sent when the bytes differ from the last time.
 */
public final class BlockEntityAutoSyncServer {
	private BlockEntityAutoSyncServer() {}

	private static final Map<BlockEntity, byte[]> SENT = new WeakHashMap<>();
	private static int ticks;

	/** Forget what watchers have, so the next check sends it again. */
	public static void invalidate(BlockEntity blockEntity) {
		SENT.remove(blockEntity);
	}

	public static void tick(MinecraftServer server) {
		if (BlockEntityAutoSync.isEmpty() || server.playerManager == null) return;
		ticks++;
		// The worlds somebody is in: vanilla's two, and RetroAPI's dimensions, which are not in server.worlds.
		Set<ServerWorld> worlds = new LinkedHashSet<>();
		for (Object player : server.playerManager.players) {
			if (((ServerPlayerEntity) player).world instanceof ServerWorld world) worlds.add(world);
		}
		for (ServerWorld world : worlds) {
			List<?> all = world.blockEntities;
			for (int i = 0; i < all.size(); i++) {
				BlockEntity blockEntity = (BlockEntity) all.get(i);
				SyncOptions options = BlockEntityAutoSync.options(blockEntity);
				// Spread over the interval by position, so they do not all land on one tick.
				if (options == null || blockEntity.isRemoved()
						|| Math.floorMod(ticks + blockEntity.x + blockEntity.z, options.interval()) != 0) {
					continue;
				}
				check(world, blockEntity, options);
			}
		}
	}

	/** Sends a block entity to its chunk's watchers if it changed since they were last told. */
	public static void check(ServerWorld world, BlockEntity blockEntity, SyncOptions options) {
		ChunkPos chunk = new ChunkPos(blockEntity.x >> 4, blockEntity.z >> 4);
		List<ServerPlayerEntity> watchers = null;
		for (Object candidate : world.players) {
			if (candidate instanceof ServerPlayerEntity player && player.activeChunks.contains(chunk)
					&& !player.pendingChunkUpdates.contains(chunk)) {
				if (watchers == null) watchers = new ArrayList<>(2);
				watchers.add(player);
			}
		}
		if (watchers == null) return;
		byte[] data = BlockEntityAutoSync.encode(blockEntity, options);
		if (data == null || Arrays.equals(data, SENT.get(blockEntity))) return;
		SENT.put(blockEntity, data);
		for (ServerPlayerEntity player : watchers) {
			BlockEntitySyncServer.send(player, blockEntity, data);
		}
	}
}
