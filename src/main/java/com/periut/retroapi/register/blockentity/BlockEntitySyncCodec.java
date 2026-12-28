package com.periut.retroapi.register.blockentity;

import com.periut.retroapi.mixin.register.BlockEntityIdsAccessor;
import com.periut.retroapi.netsync.BlockEntityAutoSync;
import com.periut.retroapi.netsync.SyncOptions;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtString;
import net.minecraft.world.World;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Turns a {@link RetroSyncedBlockEntity}'s state into the bytes that ride the
 * {@code retroapi:block_entity_sync} channel, and back. Common to both sides so the two halves can't
 * disagree about the format.
 */
public final class BlockEntitySyncCodec {

	private BlockEntitySyncCodec() {}

	/** Serialises a block entity's sync NBT, or null if it produced nothing writable. */
	public static byte[] encode(BlockEntity blockEntity) {
		if (!(blockEntity instanceof RetroSyncedBlockEntity)) {
			SyncOptions auto = BlockEntityAutoSync.options(blockEntity);
			return auto == null ? null : BlockEntityAutoSync.encode(blockEntity, auto);
		}
		try {
			NbtCompound nbt = new NbtCompound();
			((RetroSyncedBlockEntity) blockEntity).writeSyncNbt(nbt);
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			try (DataOutputStream out = new DataOutputStream(bytes)) {
				NbtIo.write(nbt, out);
			}
			return bytes.toByteArray();
		} catch (IOException e) {
			// A dropped sync is non-fatal: the block entity still works server-side, the client just
			// shows stale data until the next update.
			return null;
		}
	}

	/** Applies bytes from {@link #encode} to a block entity on the receiving side. */
	public static void decode(BlockEntity blockEntity, byte[] data) {
		if (data == null) {
			return;
		}
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
			NbtCompound nbt = NbtIo.read(in);
			blockEntity = sentKind(blockEntity, nbt);
			SyncOptions auto = BlockEntityAutoSync.configured(blockEntity);
			if (auto != null) {
				BlockEntityAutoSync.apply(blockEntity, auto, nbt);
			} else if (blockEntity instanceof RetroSyncedBlockEntity synced) {
				synced.readSyncNbt(nbt);
				synced.onSynced();
			} else {
				return;
			}
			java.util.function.BiConsumer<BlockEntity, NbtCompound> hook = BlockEntitySyncHooks.decoded;
			if (hook != null) {
				hook.accept(blockEntity, nbt);
			}
		} catch (IOException e) {
			// see encode()
		}
	}

	/**
	 * The block entity to read {@code nbt} into. A block that changes only its meta keeps its block entity on the
	 * client, but the kind can depend on the meta (a RedPower frame picked up or dropped, a wire laid into covers, an
	 * upgraded iron chest). The NBT names the kind the server has: with another one here, the block makes a new one.
	 */
	private static BlockEntity sentKind(BlockEntity blockEntity, NbtCompound nbt) {
		Class<?> kind = null;
		for (NbtElement tag : nbt.values()) {
			// Not getString: a mod may send a number of its own as "id" (IC2 crops), and that would not cast.
			if (tag instanceof NbtString id && "id".equals(tag.getKey())) {
				kind = BlockEntityIdsAccessor.retroapi$getIdToClass().get(id.value);
			}
		}
		if (kind == null || kind == blockEntity.getClass() || blockEntity.world == null) {
			return blockEntity;
		}
		World world = blockEntity.world;
		int x = blockEntity.x, y = blockEntity.y, z = blockEntity.z;
		world.removeBlockEntity(x, y, z);
		BlockEntity made = world.getBlockEntity(x, y, z);
		return made instanceof RetroSyncedBlockEntity || made != null && BlockEntityAutoSync.configured(made) != null
			? made : blockEntity;
	}
}
