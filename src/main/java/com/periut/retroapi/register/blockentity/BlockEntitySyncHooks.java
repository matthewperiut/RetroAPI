package com.periut.retroapi.register.blockentity;

import net.minecraft.block.entity.BlockEntity;

import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Seams for a dedicated server to take over how {@link RetroSyncedBlockEntity} changes leave the server
 * (RetroNetwork's mod-packet module coalesces them per tick and drops unchanged resends). Unset in
 * singleplayer and on a client, where {@link RetroBlockEntities#sync} keeps its plain behaviour.
 */
public final class BlockEntitySyncHooks {
	private BlockEntitySyncHooks() {}

	/**
	 * Offered every {@link RetroBlockEntities#sync} on the server. Returns true when it took the request (it
	 * will send the state itself, once, later in the tick), false to fall back to the per-block dirty path.
	 */
	public static volatile Predicate<BlockEntity> serverQueue;

	/**
	 * Offered every synced block entity a chunk resend carries (vanilla resends a changed region, or a few
	 * blocks, with every block entity in it: a lamp relighting a wire mat resent every wire). Returns true when
	 * it took it (sent once later in the tick, unless its watchers already have that state), false to send now.
	 */
	public static volatile Predicate<BlockEntity> chunkResendQueue;

	/**
	 * True to send no block entity with a chunk region resend that only light changes caused (a lamp toggling
	 * relights blocks around it; no block, meta or block entity changed there). Null or false: vanilla's resend.
	 */
	public static volatile java.util.function.BooleanSupplier skipLightOnlyResends;

	/** Told about every state sent to all players watching a chunk ({@link BlockEntitySyncServer#sendToAll}). */
	public static volatile BiConsumer<BlockEntity, byte[]> sentToWatchers;

	/**
	 * Told about every state sent to one player ({@link BlockEntitySyncServer#send}), on whatever path: chunk
	 * sends, sync requests, the dirty path. {@code player} is a {@code ServerPlayerEntity}.
	 */
	public static volatile SentTo sentTo;

	@FunctionalInterface
	public interface SentTo {
		void sent(Object player, BlockEntity blockEntity, byte[] data);
	}

	/** Client: told the NBT every received state was applied from ({@link BlockEntitySyncCodec#decode}). */
	public static volatile BiConsumer<BlockEntity, net.minecraft.nbt.NbtCompound> decoded;
}
