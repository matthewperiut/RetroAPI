package com.periut.retroapi.gamemode;

import net.minecraft.item.ItemStack;

/**
 * How the creative screen tells a server what it just did.
 *
 * <p>A seam, not a convenience: the screen's container is common code a dedicated server also loads,
 * while the packet-sending code is client-only and reaches {@code Minecraft}. A direct call would put
 * client classes in the container's constant pool and the server would refuse to load it. The client
 * fills this in at start-up; on a server it stays empty and nothing asks. Same shape as
 * {@code DimensionTeleporter} and {@code GuiOpener}.
 */
public interface CreativeSync {

    /** Hand me this stack. */
    void give(ItemStack stack);

    /** This inventory slot now holds this stack. */
    void setSlot(int slot, ItemStack stack);

    /** Set once from {@code RetroAPIClient}; null on a dedicated server. */
    class Holder {
        private static CreativeSync instance;

        public static void set(final CreativeSync sync) {
            instance = sync;
        }

        public static CreativeSync get() {
            return instance;
        }
    }
}
