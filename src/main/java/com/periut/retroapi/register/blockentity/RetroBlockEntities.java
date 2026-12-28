package com.periut.retroapi.register.blockentity;

import com.periut.retroapi.mixin.register.BlockEntityAccessor;
import com.periut.retroapi.netsync.BlockEntityAutoSync;
import com.periut.retroapi.netsync.SyncOptions;
import net.minecraft.block.entity.BlockEntity;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

/**
 * Registers modded block-entity classes into vanilla's string-id registry so they
 * round-trip through chunk NBT. The id is the identifier's {@code toString()}
 * (e.g. {@code "aether:freezer"}), mirroring StationAPI's {@code BlockEntityRegisterEvent}.
 *
 * <pre>{@code
 * RetroBlockEntities.register(id("freezer"), BlockEntityFreezer.class);
 * }</pre>
 */
public final class RetroBlockEntities {
	private RetroBlockEntities() {}

	public static void register(NamespacedIdentifier id, Class<? extends BlockEntity> blockEntityClass) {
		register(id.toString(), blockEntityClass);
	}

	public static void register(String id, Class<? extends BlockEntity> blockEntityClass) {
		BlockEntityAccessor.retroapi$create(blockEntityClass, id);
		// A class without sync of its own gets the automatic one.
		if (!RetroSyncedBlockEntity.class.isAssignableFrom(blockEntityClass)) {
			BlockEntityAutoSync.enableByDefault(blockEntityClass);
		}
	}

	/**
	 * Syncs a block entity class that does not implement {@link RetroSyncedBlockEntity}, however it was
	 * registered: its save NBT and its plain fields go to clients when the chunk is sent and whenever they change.
	 * {@link #register} already does this; call it for a class registered some other way, or to change the options:
	 *
	 * <pre>{@code
	 * RetroBlockEntities.autoSync(TileEnchanter.class).interval(10).exclude("lidAngle");
	 * }</pre>
	 *
	 * The class needs a registered id, since its NBT write method needs one. Exact class only, no subclasses.
	 */
	public static SyncOptions autoSync(Class<? extends BlockEntity> blockEntityClass) {
		return BlockEntityAutoSync.enable(blockEntityClass);
	}

	/** Turns the automatic sync off for a class. */
	public static void noAutoSync(Class<? extends BlockEntity> blockEntityClass) {
		BlockEntityAutoSync.disable(blockEntityClass);
	}

	/**
	 * Pushes a {@link RetroSyncedBlockEntity}'s state to the clients that can see it. Call this whenever
	 * server-side state changes in a way the client should show:
	 *
	 * <pre>{@code
	 * public void setStored(ItemStack stack) {
	 *     this.stored = stack;
	 *     RetroBlockEntities.sync(this);
	 * }
	 * }</pre>
	 *
	 * <p>Marks the block dirty, which is what routes it through vanilla's own per-chunk player tracking -
	 * so only players actually watching that chunk get the packet, and RetroAPI never has to keep a
	 * second list of who is where. A block entity that does not implement {@link RetroSyncedBlockEntity},
	 * or that has no world yet, is ignored; so is the client side, where b1.7.3 singleplayer already holds
	 * the real block entity.
	 */
	public static void sync(BlockEntity blockEntity) {
		if (blockEntity.world == null || blockEntity.world.isRemote || !BlockEntityAutoSync.isSynced(blockEntity)) {
			return;
		}
		// What vanilla BlockEntity.markDirty does (chunk needs saving), WITHOUT the virtual call: ported
		// mods override markDirty as 1.2.5's onInventoryChanged and often call sync from it (directly or
		// through a setter), which recursed forever (IC2 Nuclear Control remote thermo: StackOverflowError).
		blockEntity.world.updateBlockEntity(blockEntity.x, blockEntity.y, blockEntity.z, blockEntity);

		// An automatically synced one goes out through the block-update path below, with no coalescing module.
		if (!(blockEntity instanceof RetroSyncedBlockEntity)) {
			blockEntity.world.blockUpdateEvent(blockEntity.x, blockEntity.y, blockEntity.z);
			blockEntity.world.setBlockDirty(blockEntity.x, blockEntity.y, blockEntity.z);
			return;
		}

		// A dedicated server with RetroNetwork's mod-packet module sends the state itself, once per tick,
		// to the players watching the chunk, and only when it differs from what they were last sent.
		java.util.function.Predicate<BlockEntity> queue = BlockEntitySyncHooks.serverQueue;
		if (queue != null && queue.test(blockEntity)) {
			return;
		}

		// blockUpdateEvent, NOT setBlockDirty. They look interchangeable and are not: on a server
		// ServerWorldEventListener.setBlocksDirty is an EMPTY method - it exists for the client, which
		// uses it to re-mesh a chunk - so a change announced that way reached nobody at all. blockUpdate
		// is the callback the server implements, and it ends in PlayerManager.markDirty, which queues the
		// position on every tracked chunk that holds it; the tracker then calls sendBlockEntityUpdate,
		// where RetroAPI's own sync hook is waiting.
		blockEntity.world.blockUpdateEvent(blockEntity.x, blockEntity.y, blockEntity.z);
		// And the client's own re-render, for singleplayer and for a listening client: harmless on a
		// dedicated server, where this is the empty method above.
		blockEntity.world.setBlockDirty(blockEntity.x, blockEntity.y, blockEntity.z);
	}
}
