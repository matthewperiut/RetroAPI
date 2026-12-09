package com.periut.retroapi.client.gui;

import org.lwjgl.input.Keyboard;

/**
 * LWJGL 2 key codes, as compile-time constants.
 *
 * <p>{@code org.lwjgl.input.Keyboard}'s own fields are not constant expressions in the Legacy Fabric
 * build beta runs against, so they cannot appear in a {@code switch}. These are the same values -
 * PS/2 scan codes, which is what beta's screens receive.
 */
public final class RetroKeys {
    public static final int ESCAPE = 1;
    public static final int BACKSPACE = 14;
    public static final int TAB = 15;
    public static final int RETURN = 28;
    public static final int LCONTROL = 29;
    public static final int A = 30;
    public static final int LSHIFT = 42;
    public static final int SLASH = 53;
    public static final int LMENU = 56;
    public static final int X = 45;
    public static final int C = 46;
    public static final int V = 47;
    public static final int RSHIFT = 54;
    public static final int NUMPAD_ENTER = 156;
    public static final int RMENU = 184;
    public static final int RCONTROL = 157;
    public static final int HOME = 199;
    public static final int UP = 200;
    public static final int PAGE_UP = 201;
    public static final int LEFT = 203;
    public static final int RIGHT = 205;
    public static final int END = 207;
    public static final int DOWN = 208;
    public static final int PAGE_DOWN = 209;
    public static final int DELETE = 211;
    public static final int LMETA = 219;
    public static final int RMETA = 220;

    private RetroKeys() {
    }

    public static boolean isShiftDown() {
        return Keyboard.isKeyDown(LSHIFT) || Keyboard.isKeyDown(RSHIFT);
    }

    /** Mac keyboards drive shortcuts from Command, not Control. */
    public static boolean isControlDown() {
        return Keyboard.isKeyDown(LCONTROL) || Keyboard.isKeyDown(RCONTROL)
            || Keyboard.isKeyDown(LMETA) || Keyboard.isKeyDown(RMETA);
    }

    /**
     * Whether text fields follow macOS conventions: Option moves by word, Command by line.
     * {@code -Dretroapi.macKeys=true|false} overrides the OS check (for testing either layout).
     */
    public static final boolean MAC = Boolean.parseBoolean(System.getProperty("retroapi.macKeys",
        String.valueOf(System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac"))));

    /** Command (LWJGL's META; SDL's GUI modifier). */
    public static boolean isMetaDown() {
        return Keyboard.isKeyDown(LMETA) || Keyboard.isKeyDown(RMETA);
    }

    public static boolean isAltDown() {
        return Keyboard.isKeyDown(LMENU) || Keyboard.isKeyDown(RMENU);
    }

    /** Moves and deletes by word: Option on macOS, Control elsewhere. */
    public static boolean isWordModifierDown() {
        return MAC ? isAltDown() : Keyboard.isKeyDown(LCONTROL) || Keyboard.isKeyDown(RCONTROL);
    }

    /** Moves and deletes to the start or end of the line, as Home and End do: Command on macOS. */
    public static boolean isLineModifierDown() {
        return MAC && isMetaDown();
    }

    /**
     * Whether a typed character is really part of a shortcut and must not be inserted. Command never
     * types (SDL can still report the letter of Cmd+C as text). Control types nothing either, except
     * when Alt is held too: that is AltGr on Windows, which is how '@' or '{' is typed on many layouts.
     */
    public static boolean isShortcutChord() {
        return isMetaDown() || (Keyboard.isKeyDown(LCONTROL) || Keyboard.isKeyDown(RCONTROL)) && !isAltDown();
    }
}
