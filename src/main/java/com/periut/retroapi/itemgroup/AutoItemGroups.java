package com.periut.retroapi.itemgroup;

import com.periut.retroapi.RetroAPI;
import com.periut.retroapi.compat.StationBridge;
import com.periut.retroapi.compat.StationBridges;
import com.periut.retroapi.entity.spawnegg.SpawnEggs;
import com.periut.retroapi.registry.BlockRegistration;
import com.periut.retroapi.registry.ItemRegistration;
import com.periut.retroapi.registry.RetroRegistry;
import com.periut.retroapi.text.Text;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.core.api.util.NamespacedIdentifiers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * A creative tab for a mod that registered content but no tab of its own.
 *
 * <p>A mod that adds blocks or items and registers no tab gets one named after itself (the name from
 * its {@code fabric.mod.json}), holding everything it registered in registration order, with the
 * first of those as the icon.
 *
 * <p><b>It steps aside.</b> Registering any tab under your own namespace turns this off for that
 * namespace, and it can be turned off outright:
 *
 * <pre>{@code
 * AutoItemGroups.exclude("mymod");
 * }</pre>
 *
 * <p>StationAPI mods are collected too, read back out of StationAPI's registry. A mod that does not
 * depend on RetroAPI can opt out reflectively through {@link com.periut.retroapi.compat.RetroOptional}.
 */
public final class AutoItemGroups {
    private AutoItemGroups() {
    }

    /** Namespaces RetroAPI's own content uses, which have tabs already. */
    private static final Set<String> RESERVED = Set.of("minecraft", "retroapi");

    private static final Set<String> EXCLUDED = new LinkedHashSet<>();

    /** No automatic tab for this mod, even if it registers content and no tab. */
    public static void exclude(final String namespace) {
        if (namespace != null && !namespace.isEmpty()) {
            EXCLUDED.add(namespace);
        }
    }

    /**
     * Called from RetroAPI's init, after every mod has had its chance to register content AND its own
     * tabs - so "did this mod make a tab" has its final answer by the time it is asked.
     */
    public static void registerAll() {
        final Map<String, List<Object>> byMod = new LinkedHashMap<>();

        final List<Object> everything = new ArrayList<>(RetroRegistry.getRegistrationOrder());
        everything.addAll(stationItems());

        final Set<Integer> spawnEggs = spawnEggItemIds();

        for (final Object registration : everything) {
            final NamespacedIdentifier id = idOf(registration);
            if (id == null || RESERVED.contains(id.namespace()) || EXCLUDED.contains(id.namespace())) {
                continue;
            }
            if (spawnEggs.contains(itemIdOf(registration))) {
                continue;   // already sitting in the Spawn Eggs tab; one copy is enough
            }
            byMod.computeIfAbsent(id.namespace(), key -> new ArrayList<>()).add(registration);
        }

        byMod.forEach((namespace, content) -> {
            if (hasOwnGroup(namespace)) {
                return;
            }
            register(namespace, content);
            explain(namespace, content);
        });
    }

    /**
     * An item registered straight into StationAPI's registry, which therefore never passes through
     * {@link RetroRegistry}. Held as a numeric id because that is all the bridge can hand across
     * without RetroAPI's core linking StationAPI.
     */
    private record StationItem(NamespacedIdentifier id, int itemId) {
    }

    /** Everything StationAPI has registered; empty when StationAPI is absent. */
    private static List<StationItem> stationItems() {
        if (!FabricLoader.getInstance().isModLoaded("stationapi")) {
            return List.of();
        }

        final StationBridge bridge = StationBridges.get();
        final List<StationItem> items = new ArrayList<>();

        for (final String identifier : bridge.itemIdentifiers()) {
            final int colon = identifier == null ? -1 : identifier.indexOf(':');
            if (colon < 0) {
                continue;
            }
            final int itemId = bridge.itemId(identifier);
            if (itemId < 0) {
                continue;   // registered under an id nothing resolves; not ours to explain
            }
            // StationAPI accepts ids OSL rejects (e.g. "sdk:sdk_NadeStun_spawn_egg"); the id here only names and
            // sorts the tab entry, so lower-case it, and skip anything still invalid rather than abort init.
            final NamespacedIdentifier id;
            try {
                id = NamespacedIdentifiers.from(identifier.substring(0, colon).toLowerCase(java.util.Locale.ROOT),
                    identifier.substring(colon + 1).toLowerCase(java.util.Locale.ROOT));
            } catch (RuntimeException e) {
                continue;
            }
            items.add(new StationItem(id, itemId));
        }

        return items;
    }

    /** The tabs this class generated, so {@link #retract} only ever takes back its own. */
    private static final Set<RetroItemGroup> GENERATED = new LinkedHashSet<>();

    /**
     * Takes back the automatic tab of a namespace, and keeps any later pass from making another.
     *
     * <p>For a mod whose own tab only turns up after RetroAPI's init has already decided it had none,
     * such as one registered through BHCreative's API, which fires once the game has started.
     * A tab the mod built itself is never touched.
     */
    public static void retract(final String namespace) {
        exclude(namespace);
        GENERATED.removeIf(group -> {
            if (namespace.equals(group.getId().namespace())) {
                RetroItemGroups.unregister(group);
                return true;
            }
            return false;
        });
    }

    private static void register(final String namespace, final List<Object> content) {
        final String name = modName(namespace);

        GENERATED.add(RetroItemGroup.builder(NamespacedIdentifiers.from(namespace, "items"))
            .displayName(Text.literal(name))
            .icon(() -> firstShown(content))
            .entries(entries -> {
                for (final Object registration : content) {
                    if (registration instanceof BlockRegistration block) {
                        // Liquid blocks are world-only, like vanilla water/lava; their item would be a flat dark sprite.
                        if (block.getBlock() instanceof net.minecraft.block.LiquidBlock) continue;
                        entries.add(block.getBlock());
                    } else if (registration instanceof ItemRegistration item) {
                        entries.add(item.getItem());
                    } else if (registration instanceof StationItem station) {
                        entries.add(new ItemStack(station.itemId(), 1, 0));
                    }
                }
            })
            .build());
    }

    /** Whether this mod already put something on the tab strip itself. */
    private static boolean hasOwnGroup(final String namespace) {
        for (final RetroItemGroup group : RetroItemGroups.all()) {
            if (group.getId() != null && namespace.equals(group.getId().namespace())) {
                return true;
            }
        }
        return false;
    }

    /** The mod's own display name, falling back to its id when it has none. */
    private static String modName(final String namespace) {
        return FabricLoader.getInstance().getModContainer(namespace)
            .map(container -> container.getMetadata().getName())
            .filter(name -> name != null && !name.isEmpty())
            .orElse(namespace);
    }

    private static void explain(final String namespace, final List<Object> content) {
        final NamespacedIdentifier first = idOf(content.get(0));
        final String firstName = first == null ? "MY_BLOCK" : first.identifier().toUpperCase(Locale.ROOT);

        RetroAPI.LOGGER.debug("[RetroAPI] {} notice: no creative tab of your own was found, so one named \"{}\" "
                + "was generated for you, holding all {} of your blocks and items in registration order."
                + "\nTo build your own instead - registering ANY tab under your namespace turns this off:"
                + "\n    RetroItemGroup.builder(NamespacedIdentifiers.from(\"{}\", \"items\"))"
                + "\n        .displayName(Text.literal(\"{}\"))"
                + "\n        .icon(() -> new ItemStack({}))"
                + "\n        .entries(entries -> {{"
                + "\n            entries.add({});"
                + "\n        }})"
                + "\n        .build();"
                + "\nTo add to a tab that already exists:"
                + "\n    RetroItemGroups.modifyEntries(VanillaItemGroups.INGREDIENTS, entries -> entries.add({}));"
                + "\nTo have no tab at all:"
                + "\n    AutoItemGroups.exclude(\"{}\");",
            namespace, modName(namespace), content.size(), namespace, modName(namespace),
            firstName, firstName, firstName, namespace);
    }

    /**
     * The eggs RetroAPI put in the Spawn Eggs tab, by numeric item id.
     *
     * <p>An automatic egg belongs to the mod whose mob it hatches, so it would otherwise also land in
     * that mod's own tab and show up twice. Only RetroAPI's own eggs are listed: an egg another mod
     * registered is not in the Spawn Eggs tab, and dropping it would leave it nowhere.
     *
     * <p>Safe to read at this point because both {@code SpawnEggs.register()} and
     * {@code RetroSpawnEggs.registerAll()} run earlier in RetroAPI's init than this pass does.
     */
    private static Set<Integer> spawnEggItemIds() {
        final Set<Integer> ids = new LinkedHashSet<>();
        for (final Item egg : SpawnEggs.all()) {
            if (egg != null) {
                ids.add(egg.id);
            }
        }
        return ids;
    }

    /** Numeric item id of a registration, or {@code -1} for anything that is not an item. */
    private static int itemIdOf(final Object registration) {
        if (registration instanceof ItemRegistration item) {
            return item.getItem() == null ? -1 : item.getItem().id;
        }
        if (registration instanceof StationItem station) {
            return station.itemId();
        }
        return -1;
    }

    private static NamespacedIdentifier idOf(final Object registration) {
        if (registration instanceof BlockRegistration block) {
            return block.getId();
        }
        if (registration instanceof ItemRegistration item) {
            return item.getId();
        }
        if (registration instanceof StationItem station) {
            return station.id();
        }
        return null;
    }

    /** The icon: the first registration that is not hidden as technical, else the first one. */
    private static ItemStack firstShown(final List<Object> content) {
        for (final Object registration : content) {
            final ItemStack stack = stackOf(registration);
            if (!com.periut.retroapi.register.item.ObtainableItems.isHidden(stack)) {
                return stack;
            }
        }
        return stackOf(content.get(0));
    }

    private static ItemStack stackOf(final Object registration) {
        if (registration instanceof BlockRegistration block) {
            return new ItemStack(block.getBlock());
        }
        if (registration instanceof ItemRegistration item) {
            return new ItemStack(item.getItem());
        }
        if (registration instanceof StationItem station) {
            return new ItemStack(station.itemId(), 1, 0);
        }
        return new ItemStack(Block.STONE);
    }
}
