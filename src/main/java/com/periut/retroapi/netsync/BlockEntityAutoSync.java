package com.periut.retroapi.netsync;

import com.periut.retroapi.register.blockentity.RetroSyncedBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Block entities synced without implementing {@link RetroSyncedBlockEntity}: their save NBT, plus their plain
 * fields in one extra byte array of it, on the same channel. Register through
 * {@link com.periut.retroapi.register.blockentity.RetroBlockEntities#autoSync}.
 */
public final class BlockEntityAutoSync {
	private BlockEntityAutoSync() {}

	private static final String FIELDS_KEY = "retroapi:fields";

	private static final Map<Class<?>, SyncOptions> CLASSES = new ConcurrentHashMap<>();
	private static final Map<Class<?>, FieldSync> FIELDS = new ConcurrentHashMap<>();

	/** Enabled by registration alone, not asked for: steps aside for a class that sends its own update packet. */
	private static final Set<Class<?>> IMPLICIT = ConcurrentHashMap.newKeySet();

	public static SyncOptions enable(Class<? extends BlockEntity> type) {
		IMPLICIT.remove(type);
		return CLASSES.computeIfAbsent(type, c -> new SyncOptions());
	}

	/** What registration does: on, unless the class turns out to network itself. */
	public static void enableByDefault(Class<? extends BlockEntity> type) {
		if (CLASSES.putIfAbsent(type, new SyncOptions()) == null) IMPLICIT.add(type);
	}

	public static void disable(Class<? extends BlockEntity> type) {
		CLASSES.remove(type);
		IMPLICIT.remove(type);
	}

	/** Server: the options to send this block entity with, or null when it is not sent automatically. */
	public static SyncOptions options(BlockEntity blockEntity) {
		SyncOptions options = configured(blockEntity);
		return options != null && IMPLICIT.contains(blockEntity.getClass()) && sendsOwnPacket(blockEntity)
			? null : options;
	}

	/**
	 * What the class is set up for, or null; what a client applies received state with. A class with its own sync
	 * is never one.
	 */
	public static SyncOptions configured(BlockEntity blockEntity) {
		return blockEntity instanceof RetroSyncedBlockEntity ? null : CLASSES.get(blockEntity.getClass());
	}

	/** Vanilla's own route (signs): non-null means the block entity already sends itself. */
	private static boolean sendsOwnPacket(BlockEntity blockEntity) {
		try {
			return blockEntity.createUpdatePacket() != null;
		} catch (RuntimeException broken) {
			return true; // vanilla asks the same on every block update; leave the class alone
		}
	}

	/** Whether RetroAPI sends this block entity's state at all, by either route. */
	public static boolean isSynced(BlockEntity blockEntity) {
		return blockEntity instanceof RetroSyncedBlockEntity || options(blockEntity) != null;
	}

	public static boolean isEmpty() {
		return CLASSES.isEmpty();
	}

	private static FieldSync fields(BlockEntity blockEntity, SyncOptions options) {
		return FIELDS.computeIfAbsent(blockEntity.getClass(), c -> GameValues.fields(c, options.excluded()));
	}

	/** Server: the bytes to send, or null when the class cannot be written (no id, or its write method throws). */
	public static byte[] encode(BlockEntity blockEntity, SyncOptions options) {
		if (GameValues.failed(blockEntity.getClass(), "Writing sync NBT")) return null;
		try {
			NbtCompound nbt = new NbtCompound();
			if (options.nbt()) {
				blockEntity.writeNbt(nbt);
			}
			if (options.fields()) {
				Map<String, byte[]> state = new LinkedHashMap<>();
				fields(blockEntity, options).write(blockEntity, state);
				if (!state.isEmpty()) nbt.putByteArray(FIELDS_KEY, StateMessage.write(state));
			}
			return GameValues.bytes(nbt);
		} catch (IOException | RuntimeException e) {
			GameValues.warnOnce(blockEntity.getClass(), "Writing sync NBT", e);
			return null;
		}
	}

	/** Client: applies what {@link #encode} wrote. */
	public static void apply(BlockEntity blockEntity, SyncOptions options, NbtCompound nbt) {
		boolean hasFields = false;
		for (Object value : nbt.values()) {
			hasFields |= FIELDS_KEY.equals(((NbtElement) value).getKey());
		}
		try {
			FieldSync fields = options.fields() ? fields(blockEntity, options) : null;
			if (options.nbt()) {
				Object[] local = fields == null ? null : fields.save(blockEntity);
				blockEntity.readNbt(nbt);
				if (local != null) fields.restore(blockEntity, local);
			}
			if (fields != null && hasFields) {
				// An entity named here but not on the client yet is picked up by the next change.
				fields.read(blockEntity, StateMessage.read(nbt.getByteArray(FIELDS_KEY)));
			}
		} catch (IOException | RuntimeException e) {
			GameValues.warnOnce(blockEntity.getClass(), "Reading sync NBT", e);
		}
	}
}
