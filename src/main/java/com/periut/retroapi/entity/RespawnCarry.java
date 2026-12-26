package com.periut.retroapi.entity;

import com.periut.retroapi.commands.api.PlayerWarps;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

/**
 * What a player keeps when they respawn. Beta builds a new player entity for that and copies nothing but
 * the spawn point, so anything meant to outlive a death has to be handed over.
 */
public final class RespawnCarry {
	private RespawnCarry() {
	}

	public static void carry(PlayerEntity dead, PlayerEntity fresh) {
		carry(dead.inventory.main, fresh.inventory.main);
		carry(dead.inventory.armor, fresh.inventory.armor);
		((PlayerWarps) fresh).spc$setWarpString(((PlayerWarps) dead).spc$getWarpString());
	}

	/** Already empty unless something (the keepInventory rule) stopped the death from dropping it. */
	private static void carry(ItemStack[] dead, ItemStack[] fresh) {
		for (int i = 0; i < dead.length; i++) {
			if (dead[i] != null) fresh[i] = dead[i]; // else: what a mod of its own kind gave the new player stays
		}
	}
}
