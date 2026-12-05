package com.periut.retroapi.compat;

import com.periut.retroapi.itemgroup.AutoItemGroups;
import com.periut.retroapi.entity.spawnegg.RetroSpawnEggs;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

/**
 * The bits of RetroAPI a mod can drive without depending on RetroAPI.
 *
 * <p>RetroAPI gives every mod a creative tab and spawn eggs automatically; this lets a mod opt out
 * without a hard dependency. Signatures use only {@code String} and primitives - no RetroAPI type -
 * so the caller's reflection stays trivial:
 *
 * <pre>{@code
 * if (FabricLoader.getInstance().isModLoaded("retroapi")) {
 *     Class.forName("com.periut.retroapi.compat.RetroOptional")
 *         .getMethod("excludeItemGroup", String.class)
 *         .invoke(null, "mymod");
 * }
 * }</pre>
 *
 * <p>Or copy {@code RetroCompat.java} out of RetroAPI's {@code templates} resource folder, which wraps
 * all of this including the mod check and the exception handling.
 *
 * <p><b>Timing.</b> Call from a {@code stationapi:event_bus} listener, a {@code retroapi} entrypoint,
 * or anywhere else that runs before RetroAPI's init finishes. The automatic passes read these
 * exclusions at the end of init, so anything registered by then is in time.
 */
public final class RetroOptional {
    private RetroOptional() {
    }

    /** No automatic creative tab for this mod. Registering a tab of your own does this implicitly. */
    public static void excludeItemGroup(final String namespace) {
        AutoItemGroups.exclude(namespace);
    }

    /** No automatic spawn eggs for anything this mod registers. */
    public static void excludeSpawnEggs(final String namespace) {
        RetroSpawnEggs.excludeMod(namespace);
    }

    /**
     * No automatic spawn egg for one mob.
     *
     * @param entityPath the entity's own name as registered, e.g. {@code "ShadowWolf"} - not snake_case
     */
    public static void excludeSpawnEgg(final String namespace, final String entityPath) {
        RetroSpawnEggs.exclude(NamespacedIdentifiers.from(namespace, entityPath));
    }

    /**
     * Whether RetroAPI is the one that will be doing the above. Always {@code true} when this class
     * loads at all - it exists so a caller can probe for the facade without guessing at a method
     * signature, and so a reflective wrapper has something harmless to warm up on.
     */
    public static boolean isAvailable() {
        return true;
    }
}
