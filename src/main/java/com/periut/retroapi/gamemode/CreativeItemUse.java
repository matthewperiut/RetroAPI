package com.periut.retroapi.gamemode;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

/**
 * Creative does not spend what it uses.
 *
 * <p>Beta's use paths each spend the stack themselves: {@code BlockItem} and food decrement it, and a
 * bucket hands back a <em>different</em> stack for the slot. So both are restored - the stack that was
 * in the slot and the count it had: snapshot {@link #before} the use, put it back {@link #after}, and
 * no use path has to know about game modes.
 */
public final class CreativeItemUse {
    private CreativeItemUse() {
    }

    /** What the player was holding, or null when nothing needs restoring. */
    public record Snapshot(int slot, ItemStack stack, int count) {
    }

    /** @return the state to hand back to {@link #after}, or null if this use should be left alone */
    public static Snapshot before(final PlayerEntity player) {
        if (player == null || RetroGameModes.get(player) != RetroGameMode.CREATIVE) {
            return null;
        }

        final int slot = player.inventory.selectedSlot;
        if (slot < 0 || slot >= player.inventory.main.length) {
            return null;
        }

        final ItemStack held = player.inventory.main[slot];
        return held == null ? null : new Snapshot(slot, held, held.count);
    }

    public static void after(final PlayerEntity player, final Snapshot snapshot) {
        if (player == null || snapshot == null) {
            return;
        }
        player.inventory.main[snapshot.slot()] = snapshot.stack();
        snapshot.stack().count = snapshot.count();
    }
}
