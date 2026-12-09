package com.periut.retroapi.client.screen;

import net.minecraft.item.ItemStack;

/**
 * A screen that is not a container but still draws items (a guide book, a catalogue). Recipe viewers
 * ask it for the stack under the pointer, so their hover keys (recipe, usage) work there too, and may
 * open over it and return to it.
 *
 * <p>The screen should also offer its key presses to {@link RetroScreenOverlays#hoverKeyPressed} first.
 */
public interface RetroHoveredStack {
    /** The stack drawn under this point (screen coordinates), or null. */
    ItemStack getHoveredStack(int mouseX, int mouseY);
}
