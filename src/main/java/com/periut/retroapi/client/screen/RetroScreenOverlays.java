package com.periut.retroapi.client.screen;

import net.minecraft.client.gui.screen.Screen;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The registered {@link RetroScreenOverlay}s, asked by screens with widgets of their own.
 *
 * <pre>{@code
 * // overlay mod, client entrypoint
 * RetroScreenOverlays.register(new RetroScreenOverlay() { ... });
 *
 * // a screen, before using a click or the wheel on its own widgets
 * if (RetroScreenOverlays.ownsPoint(this, mouseX, mouseY)) { super.mouseClicked(...); return; }
 * }</pre>
 */
public final class RetroScreenOverlays {
    private static final List<RetroScreenOverlay> OVERLAYS = new CopyOnWriteArrayList<>();

    private RetroScreenOverlays() {
    }

    public static void register(final RetroScreenOverlay overlay) {
        OVERLAYS.add(overlay);
    }

    public static boolean ownsPoint(final Screen screen, final int mouseX, final int mouseY) {
        for (final RetroScreenOverlay overlay : OVERLAYS) {
            if (overlay.ownsPoint(screen, mouseX, mouseY)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasTextFocus(final Screen screen) {
        for (final RetroScreenOverlay overlay : OVERLAYS) {
            if (overlay.hasTextFocus(screen)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a text box on {@code screen} has the keyboard: RetroAPI's creative search box or a
     * registered overlay's box. Mods that poll keys while a screen is open (keybinds, inventory
     * shortcuts) should do nothing while this is true, so typing never triggers them.
     */
    public static boolean isTyping(final Screen screen) {
        if (screen instanceof RetroCreativeScreen creative && creative.isSearchFocused()) {
            return true;
        }
        return screen != null && hasTextFocus(screen);
    }

    /** Whether an overlay used a key aimed at the item under the pointer. See {@link RetroScreenOverlay#hoverKeyPressed}. */
    public static boolean hoverKeyPressed(final Screen screen, final char typed, final int keyCode) {
        for (final RetroScreenOverlay overlay : OVERLAYS) {
            if (overlay.hoverKeyPressed(screen, typed, keyCode)) {
                return true;
            }
        }
        return false;
    }

    public static void releaseTextFocus(final Screen screen) {
        for (final RetroScreenOverlay overlay : OVERLAYS) {
            overlay.releaseTextFocus(screen);
        }
    }
}
