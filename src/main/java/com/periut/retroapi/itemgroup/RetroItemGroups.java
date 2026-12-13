package com.periut.retroapi.itemgroup;

import net.minecraft.item.ItemStack;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Every creative tab there is, in the order they appear.
 *
 * <p>RetroAPI's own vanilla-content tabs are registered first (see {@link VanillaItemGroups}), so a
 * mod's group lands after them, which is where modern puts modded groups too.
 *
 * <p>To add items to somebody else's group - including a vanilla one - use {@link #modifyEntries},
 * the equivalent of Fabric's {@code ItemGroupEvents.modifyEntriesEvent}.
 */
public final class RetroItemGroups {
    private RetroItemGroups() {
    }

    private static final List<RetroItemGroup> GROUPS = new ArrayList<>();

    static RetroItemGroup register(final RetroItemGroup group) {
        final RetroItemGroup existing = get(group.getId());
        if (existing != null) {
            return existing;
        }
        GROUPS.add(group);
        return group;
    }

    /** Only for {@link AutoItemGroups#retract}: a generated tab giving way to the mod's own. */
    static void unregister(final RetroItemGroup group) {
        GROUPS.remove(group);
    }

    public static List<RetroItemGroup> all() {
        VanillaItemGroups.ensureRegistered();
        return GROUPS;
    }

    public static RetroItemGroup get(final NamespacedIdentifier id) {
        for (final RetroItemGroup group : GROUPS) {
            if (group.getId().equals(id)) {
                return group;
            }
        }
        return null;
    }

    /**
     * Adds entries to an existing group.
     *
     * <pre>{@code
     * RetroItemGroups.modifyEntries(VanillaItemGroups.INGREDIENTS, entries -> entries.add(MY_GEM));
     * }</pre>
     */
    public static void modifyEntries(final RetroItemGroup group, final RetroItemGroup.EntryCollector collector) {
        if (group != null && collector != null) {
            group.addModifier(collector);
        }
    }

    /**
     * Puts entries right after an anchor's slot in a group, instead of at its end.
     *
     * <pre>{@code
     * RetroItemGroups.addAfter(VanillaItemGroups.TOOLS, "mymod",
     *     () -> new ItemStack(Item.DIAMOND_PICKAXE),
     *     entries -> entries.add(MY_DRILL));
     * }</pre>
     *
     * <p>Both the anchor and the entries are read when the tab is built, not here, so a mod's own
     * items (whose numbers move when a world opens) are always current; wrap them in a lambda rather
     * than building an {@link ItemStack} now. Rules:
     * <ul>
     *   <li>The run goes right after the first slot with the anchor's item id and metadata.</li>
     *   <li>Several mods on one anchor: alphabetical by {@code modId}, whatever order they registered in.
     *       One mod's entries keep the order it gave them.</li>
     *   <li>A {@code null} anchor, or one nothing matches, puts the entries at the end of the tab.</li>
     * </ul>
     * An anchor can be any entry in the tab, including one another mod placed with {@code addAfter}.
     * An anchor nothing matches (or one in a cycle) sends the entries to the end.
     *
     * @param modId    the adding mod's id; sets the order between mods on one anchor
     * @param anchor   returns the anchor stack, or {@code null} for the end of the tab
     * @param entries  the entries to add
     */
    public static void addAfter(final RetroItemGroup group, final String modId,
                                final Supplier<ItemStack> anchor, final RetroItemGroup.EntryCollector entries) {
        if (group != null && entries != null) {
            group.addPlacement(new RetroItemGroup.Placement(modId == null ? "" : modId, anchor, entries));
        }
    }
}
