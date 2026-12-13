package com.periut.retronetwork.predict.server;

import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;

/** Catches the ItemEntity a player's {@code dropSelectedItem} spawns, on the server thread. */
public final class DropCapture {

	private DropCapture() {}

	private static PlayerEntity capturing;
	private static ItemEntity captured;

	static void begin(PlayerEntity player) {
		capturing = player;
		captured = null;
	}

	static ItemEntity end() {
		ItemEntity item = captured;
		capturing = null;
		captured = null;
		return item;
	}

	/** From PlayerEntity.spawnItem. */
	public static void offer(PlayerEntity player, ItemEntity item) {
		if (capturing == player && captured == null) {
			captured = item;
		}
	}
}
