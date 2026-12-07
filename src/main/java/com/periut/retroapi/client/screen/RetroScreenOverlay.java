package com.periut.retroapi.client.screen;

import net.minecraft.client.gui.screen.Screen;

/**
 * Something another mod draws over container screens it does not own: an item list, a recipe panel,
 * a search box. Registered with {@link RetroScreenOverlays}.
 *
 * <p>Beta has no input events, so an overlay hooks the base screen's handlers, and a screen that
 * overrides them (RetroAPI's creative inventory) would otherwise act on the same click, wheel or key
 * first. Screens with widgets of their own ask these questions before using one, so each event goes
 * to exactly one owner.
 */
public interface RetroScreenOverlay {

    /**
     * Whether the overlay has something under this point (screen coordinates). A click or wheel there
     * is the overlay's: the screen leaves its own widgets alone and passes the event on to the base
     * class, where the overlay picks it up.
     */
    default boolean ownsPoint(final Screen screen, final int mouseX, final int mouseY) {
        return false;
    }

    /** Whether one of the overlay's text boxes has the keyboard. The screen then hands every key on. */
    default boolean hasTextFocus(final Screen screen) {
        return false;
    }

    /** The screen's own text box took the keyboard: the overlay drops its focus. */
    default void releaseTextFocus(final Screen screen) {
    }
}
