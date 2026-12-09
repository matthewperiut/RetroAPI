package com.periut.retroapi.entity.spawnegg;

import com.periut.retroapi.register.item.RetroItemAccess;
import net.minecraft.item.Item;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The spawn eggs, one per mob beta has, in the order modern's Spawn Eggs tab lists them.
 *
 * <p>Registered under {@code minecraft:} like the command blocks: vanilla items beta happens not to
 * have yet. The one departure from modern's naming is {@code minecraft:pigman_spawn_egg} ("Pigman
 * Spawn Egg"): in a beta world the zombified piglin is still a pigman.
 *
 * <p>The textures are modern's own per-mob sprites, so there is nothing to recolour. No egg for Giant
 * or Monster: modern has none either, and beta never spawns them.
 */
public final class SpawnEggs {
    private SpawnEggs() {
    }

    /** Egg name (also its texture) -> the vanilla {@code EntityRegistry} id it spawns. */
    private static final Map<String, String> EGGS = new LinkedHashMap<>();

    static {
        // Modern's Spawn Eggs tab order: the farm animals, then the rest of the passives, then the
        // hostiles, each group alphabetical.
        EGGS.put("chicken_spawn_egg", "Chicken");
        EGGS.put("cow_spawn_egg", "Cow");
        EGGS.put("pig_spawn_egg", "Pig");
        EGGS.put("sheep_spawn_egg", "Sheep");
        EGGS.put("wolf_spawn_egg", "Wolf");
        EGGS.put("squid_spawn_egg", "Squid");
        EGGS.put("skeleton_spawn_egg", "Skeleton");
        EGGS.put("zombie_spawn_egg", "Zombie");
        EGGS.put("spider_spawn_egg", "Spider");
        EGGS.put("creeper_spawn_egg", "Creeper");
        EGGS.put("slime_spawn_egg", "Slime");
        EGGS.put("ghast_spawn_egg", "Ghast");
        EGGS.put("pigman_spawn_egg", "PigZombie");
    }

    /** RetroAPI's plain egg, for a modded mob whose author has not drawn one. */
    public static final NamespacedIdentifier DEFAULT_TEXTURE =
        NamespacedIdentifiers.from("retroapi", "spawn_egg");

    private static final Map<String, Item> REGISTERED = new LinkedHashMap<>();

    /** Every egg, in tab order. Empty until {@link #register()} has run. */
    public static List<Item> all() {
        return new ArrayList<>(REGISTERED.values());
    }

    /** The egg the creative tab shows on its own icon: modern's Spawn Eggs tab uses the creeper's. */
    public static Item icon() {
        return REGISTERED.get("minecraft:creeper_spawn_egg");
    }

    /**
     * Called from RetroAPI's own init, next to the command blocks - after the item registration
     * events, so a mod's mob is registered by then and could be given an egg the same way.
     */
    public static void register() {
        if (vanillaRegistered) {
            return;
        }
        vanillaRegistered = true;

        // A mod may already have registered its own eggs with registerFor from its initRetro, which runs
        // before this. Those must not stop the vanilla set, and the tab still lists vanilla's first.
        final Map<String, Item> earlier = new LinkedHashMap<>(REGISTERED);
        REGISTERED.clear();
        EGGS.forEach((name, entityId) -> registerFor(NamespacedIdentifiers.from("minecraft", name), entityId,
            NamespacedIdentifiers.from("retroapi", name)));
        earlier.forEach(REGISTERED::putIfAbsent);
    }

    private static boolean vanillaRegistered;

    /**
     * One egg, for anyone building them: the vanilla set above, and the automatic ones
     * {@link RetroSpawnEggs} makes for a mod's own mobs.
     *
     * @param itemId   what to register the item as, e.g. {@code mymod:big_dog_spawn_egg}
     * @param entityId the vanilla {@code EntityRegistry} string this egg spawns
     * @param texture  the sprite, which may be {@link #DEFAULT_TEXTURE}
     */
    public static Item registerFor(final NamespacedIdentifier itemId, final String entityId,
                                   final NamespacedIdentifier texture) {
        return registerFor(itemId, entityId, texture, NO_TINT);
    }

    /** Passed as {@code tint} to leave an egg its own colours. */
    public static final int NO_TINT = -1;

    /**
     * The same, with a {@code 0xRRGGBB} multiply over the sprite.
     *
     * <p>{@link #DEFAULT_TEXTURE} is drawn greyscale so this works. The tint is a render-time pass
     * ({@link RetroItemAccess#overlay(NamespacedIdentifier, int)}) rather than a stitched layer,
     * because a flattened layer cannot be coloured afterwards.
     *
     * @param tint {@code 0xRRGGBB}, or {@link #NO_TINT} to leave the sprite alone
     */
    public static Item registerFor(final NamespacedIdentifier itemId, final String entityId,
                                   final NamespacedIdentifier texture, final int tint) {
        final Item existing = REGISTERED.get(itemId.toString());
        if (existing != null) {
            return existing;
        }

        ClassicSpawnEggs.reserveTextures();
        RetroItemAccess access = RetroItemAccess.of(new SpawnEggItem(RetroItemAccess.AUTO_ID, entityId))
            .texture(texture);
        if (tint != NO_TINT) {
            access = access.overlay(texture, tint);
        }

        final Item egg = access.register(itemId);
        REGISTERED.put(itemId.toString(), egg);
        return egg;
    }
}
