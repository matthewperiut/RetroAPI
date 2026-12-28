package com.periut.retroapi.register.blockentity;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.netsync.BlockEntityAutoSync;
import com.periut.retroapi.netsync.server.BlockEntityAutoSyncServer;
import com.periut.retroapi.network.RetroAPINetworking;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import java.util.List;
import net.minecraft.world.ServerWorld;

/**
 * Server-only half of block-entity sync. Kept in its own class - the same shape as
 * {@code StateSyncServer} - so a client environment never loads ServerPlayerEntity or
 * ServerPlayNetworking; callers only reach it from SERVER-side mixins.
 */
public final class BlockEntitySyncServer {

	private BlockEntitySyncServer() {}

	/** Answers a client's "what is in this chunk?" with every synced block entity inside it. */
	public static void sendChunk(ServerPlayerEntity player, int chunkX, int chunkZ) {
		if (player == null || !(player.world instanceof ServerWorld world)) {
			return;
		}
		// Only a chunk the player could actually be watching, so the request cannot be used to read
		// block entities from across the world.
		if (Math.abs(chunkX - ((int) player.x >> 4)) > 16 || Math.abs(chunkZ - ((int) player.z >> 4)) > 16) {
			return;
		}

		final int x = chunkX << 4;
		final int z = chunkZ << 4;
		for (final Object candidate : world.getBlockEntities(x, 0, z, x + 16, 128, z + 16)) {
			if (candidate instanceof BlockEntity blockEntity && BlockEntityAutoSync.isSynced(blockEntity)) {
				sendTo(player, blockEntity);
			}
		}
	}

	/** Beta's own view distance, in blocks: the furthest a joining player can already be watching. */
	private static final int VIEW_RADIUS = 10 * 16;

	/**
	 * Everything synced within sight of a player who has just become reachable.
	 *
	 * <p>RetroAPI's sync rides vanilla's chunk send, but at join time those chunks go out before the
	 * client has registered its channels, and OSL <em>drops</em> (does not queue) a send to a player
	 * whose channel is not ready. So the state is sent again here, from
	 * {@code ServerConnectionEvents.PLAY_READY}, the first moment a send to this player goes anywhere.
	 */
	public static void sendNearby(ServerPlayerEntity player) {
		if (player == null || !(player.world instanceof ServerWorld world)) {
			return;
		}

		final int x = (int) player.x;
		final int z = (int) player.z;
		final List<?> found = world.getBlockEntities(
			x - VIEW_RADIUS, 0, z - VIEW_RADIUS, x + VIEW_RADIUS, 128, z + VIEW_RADIUS);

		for (final Object candidate : found) {
			if (candidate instanceof BlockEntity blockEntity && BlockEntityAutoSync.isSynced(blockEntity)) {
				sendTo(player, blockEntity);
			}
		}
	}

	/** Sends one block entity's state to a single player. */
	public static void sendTo(ServerPlayerEntity player, BlockEntity blockEntity) {
		byte[] data = BlockEntitySyncCodec.encode(blockEntity);
		if (data == null) {
			return;
		}
		send(player, blockEntity, data);
		// This player may now have something newer than the other watchers: the next check tells everyone.
		if (BlockEntityAutoSync.options(blockEntity) != null) {
			BlockEntityAutoSyncServer.invalidate(blockEntity);
		}
	}

	/** Sends one block entity's state to every player in a list (the chunk's trackers). */
	public static void sendToAll(List<?> players, BlockEntity blockEntity) {
		if (players == null || players.isEmpty()) {
			return;
		}
		byte[] data = BlockEntitySyncCodec.encode(blockEntity);
		if (data == null) {
			return;
		}
		java.util.function.BiConsumer<BlockEntity, byte[]> sent = BlockEntitySyncHooks.sentToWatchers;
		if (sent != null) {
			sent.accept(blockEntity, data);
		}
		for (Object player : players) {
			if (player instanceof ServerPlayerEntity) {
				send((ServerPlayerEntity) player, blockEntity, data);
			}
		}
		// Sent past the automatic check's record of what watchers have.
		if (BlockEntityAutoSync.options(blockEntity) != null) {
			BlockEntityAutoSyncServer.invalidate(blockEntity);
		}
	}

	/** A custom payload holds less than 32767 bytes: position (12), array length (3), then the state. */
	private static final int MAX_STATE = 32750;
	private static boolean warnedTooBig;

	public static void send(ServerPlayerEntity player, BlockEntity blockEntity, byte[] data) {
		if (data.length > MAX_STATE) {
			// Sending it would throw, which stops the server or drops a joining player.
			if (!warnedTooBig) {
				warnedTooBig = true;
				RetroAPI.LOGGER.warn("Block entity {} at {},{},{} has a {}-byte sync state, over the packet limit; not sent (further ones are skipped silently)",
					blockEntity.getClass().getName(), blockEntity.x, blockEntity.y, blockEntity.z, data.length);
			}
			return;
		}
		BlockEntitySyncHooks.SentTo hook = BlockEntitySyncHooks.sentTo;
		if (hook != null) {
			hook.sent(player, blockEntity, data);
		}
		ServerPlayNetworking.send(player, RetroAPINetworking.BLOCK_ENTITY_SYNC_CHANNEL, buf -> {
			buf.writeInt(blockEntity.x);
			buf.writeInt(blockEntity.y);
			buf.writeInt(blockEntity.z);
			buf.writeByteArray(data);
		});
	}
}
