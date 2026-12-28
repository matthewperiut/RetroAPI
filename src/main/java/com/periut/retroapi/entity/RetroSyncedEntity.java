package com.periut.retroapi.entity;

import net.minecraft.nbt.NbtCompound;

/**
 * Override hook for the automatic entity state sync, the entity counterpart of
 * {@link com.periut.retroapi.register.blockentity.RetroSyncedBlockEntity}: an entity that implements it decides
 * itself what the client gets, in place of its NBT save methods. Its plain fields are then not synced unless the
 * registration says {@link EntityRegistration#syncFields}.
 */
public interface RetroSyncedEntity {
	/** Server: what the client needs. Called every few ticks; the client is told when the result differs. */
	void writeSyncNbt(NbtCompound nbt);

	/** Client: applies what {@link #writeSyncNbt} wrote. */
	void readSyncNbt(NbtCompound nbt);

	/** Client: after a state update was applied. */
	default void onSynced() {
	}
}
