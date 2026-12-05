package com.periut.retroapi.register.blockentity;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;

/**
 * Marks a block entity whose data the server should send to clients - the thing beta simply does not
 * have for modded blocks.
 *
 * <p>b1.7.3's protocol has no generic block-entity packet (only the sign packet carries block-entity
 * data), so anything that is not an inventory - a tank's fluid level, a machine's progress bar, a
 * barrel's displayed stack - otherwise has no way to reach the client.
 *
 * <p>Implement this on the block entity and RetroAPI carries its NBT over its own channel:
 *
 * <pre>
 * public class BarrelBlockEntity extends BlockEntity implements RetroSyncedBlockEntity {
 *     public ItemStack stored;
 *
 *     &#64;Override public void writeNbt(NbtCompound nbt) { ... }   // used for both disk and wire
 *     &#64;Override public void readNbt(NbtCompound nbt)  { ... }
 * }
 *
 * // whenever the contents change on the server:
 * RetroBlockEntities.sync(this);
 * </pre>
 *
 * <p>Sync happens automatically in two places once the interface is present: when a chunk is first sent
 * to a player, and whenever the block is marked dirty ({@code world.setBlockDirty(x, y, z)}), which is
 * also what {@link RetroBlockEntities#sync} does. Skipped in singleplayer, where the client already
 * holds the real block entity.
 *
 * <p>Override {@link #writeSyncNbt}/{@link #readSyncNbt} when the wire form should differ from the disk
 * form, e.g. to leave a big inventory out of a packet that only needs to update a progress bar.
 *
 * <p>The block entity must be registered with
 * {@link RetroBlockEntities#register(net.ornithemc.osl.core.api.util.NamespacedIdentifier, Class)}: the
 * wire form is NBT, and vanilla's {@code writeNbt} refuses to write a class it has no id for.
 */
public interface RetroSyncedBlockEntity {

	/**
	 * Writes what the client needs. Defaults to the same NBT that goes to disk, which is right for most
	 * block entities; narrow it when the disk form is bigger than the client needs.
	 */
	default void writeSyncNbt(NbtCompound nbt) {
		((BlockEntity) this).writeNbt(nbt);
	}

	/** Applies NBT written by {@link #writeSyncNbt} on the client. Mirror any narrowing you did there. */
	default void readSyncNbt(NbtCompound nbt) {
		((BlockEntity) this).readNbt(nbt);
	}

	/**
	 * Called on the client right after {@link #readSyncNbt}. RetroAPI already re-renders the block, so
	 * override this only for extra work - restarting an animation, invalidating a cached model.
	 */
	default void onSynced() {
	}
}
