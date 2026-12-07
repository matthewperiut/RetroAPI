package com.periut.retroapi.register.item;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which ids name something a player can actually hold.
 *
 * <p>Beta's block list is full of forms that exist only as world states: the lit copy of a furnace,
 * the powered copy of a repeater, the unlit redstone torch, farmland, wheat, fire, flowing water, the
 * two halves of a piston mid-push. None of them is an item, and offering them where an ITEM is wanted
 * - {@code /give}, the creative search tab - is offering something that cannot be given.
 *
 * <p>Separate from "does this id exist", which is what a BLOCK argument wants: {@code /setblock
 * minecraft:fire} is a perfectly reasonable thing to type, and this list must not shrink it.
 *
 * <p>One list, used by both the creative screen and the command suggestions, so the two cannot drift
 * apart into "the tab hides it but the command offers it".
 */
public final class ObtainableItems {
    private ObtainableItems() {
    }

    /** Ids a mod declared technical: every damage value is hidden. */
    private static final Set<Integer> HIDDEN_IDS = ConcurrentHashMap.newKeySet();
    /** Single (id, damage) pairs a mod declared technical, e.g. the "active" meta of a machine block. */
    private static final Set<Long> HIDDEN_STACKS = ConcurrentHashMap.newKeySet();

    static {
        // Hidden ids are plain numbers; follow the blocks and items when a world or server moves them.
        com.periut.retroapi.registry.event.IdRemapCallback.EVENT.register(ObtainableItems::remapHidden);
    }

    private static void remapHidden(final com.periut.retroapi.registry.IdRemap remap) {
        final Set<Integer> ids = new java.util.HashSet<>();
        for (final int id : HIDDEN_IDS) {
            ids.add(remap.map(id));
        }
        HIDDEN_IDS.clear();
        HIDDEN_IDS.addAll(ids);
        final Set<Long> stacks = new java.util.HashSet<>();
        for (final long key : HIDDEN_STACKS) {
            stacks.add(((long) remap.map((int) (key >> 32)) << 32) | (key & 0xFFFFFFFFL));
        }
        HIDDEN_STACKS.clear();
        HIDDEN_STACKS.addAll(stacks);
    }

    /**
     * Declares a mod block or item technical: a world-only state (a lit/active copy, a crop, a door
     * half, a multiblock part, a liquid, a pipe or cable block placed by a separate item). It is then
     * left out of every creative tab, the search tab, item lists such as NEI, {@code /give} and
     * pick-block - the same treatment vanilla's own technical blocks get from {@link #isTechnicalBlock}.
     *
     * <p>Call from {@code initRetro} (both sides), so the server refuses to hand it out too.
     */
    public static void hide(final int id) {
        if (id > 0) {
            HIDDEN_IDS.add(id);
        }
    }

    public static void hide(final Block block) {
        if (block != null) {
            hide(block.id);
        }
    }

    public static void hide(final Item item) {
        if (item != null) {
            hide(item.id);
        }
    }

    /**
     * Hides one damage value of an id from tabs and item lists (the id itself stays obtainable, so
     * {@code /give} with another damage still works). For a block whose metadata mixes items and states.
     */
    public static void hide(final int id, final int damage) {
        if (id > 0) {
            HIDDEN_STACKS.add(((long) id << 32) | (damage & 0xFFFFFFFFL));
        }
    }

    /**
     * Every single (id, damage) pair hidden with {@link #hide(int, int)}, packed as
     * {@code (long) id << 32 | damage}, for an item list that keeps its own blacklist (AMI) and
     * has to be told about each hidden stack rather than asked per stack. Read-only view.
     */
    public static Set<Long> hiddenStacks() {
        return java.util.Collections.unmodifiableSet(HIDDEN_STACKS);
    }

    /** Whether a mod declared this id technical with {@link #hide(int)}. */
    public static boolean isHidden(final int id) {
        return HIDDEN_IDS.contains(id);
    }

    /** Whether this stack must not be listed: its id is hidden, or that exact damage value is. */
    public static boolean isHidden(final ItemStack stack) {
        return stack == null || HIDDEN_IDS.contains(stack.itemId)
            || HIDDEN_STACKS.contains(((long) stack.itemId << 32) | (stack.getDamage() & 0xFFFFFFFFL));
    }

    /**
     * Blocks that exist only as world states: fluids, fire, the piston's moving parts, the lit variants
     * a block switches to itself, the double slab two slabs become. Modern has no items for any of them
     * either, and a creative tab full of them is how a backport looks unfinished.
     */
    public static boolean isTechnicalBlock(final int blockId) {
        return blockId == Block.FLOWING_WATER.id || blockId == Block.WATER.id
            || blockId == Block.FLOWING_LAVA.id || blockId == Block.LAVA.id
            || blockId == Block.FIRE.id || blockId == Block.NETHER_PORTAL.id
            || blockId == Block.PISTON_HEAD.id || blockId == Block.MOVING_PISTON.id
            || blockId == Block.DOUBLE_SLAB.id
            || blockId == Block.LIT_FURNACE.id || blockId == Block.LIT_REDSTONE_ORE.id
            || blockId == Block.REDSTONE_TORCH.id
            || blockId == Block.WALL_SIGN.id || blockId == Block.LOCKED_CHEST.id
            || blockId == Block.FARMLAND.id || blockId == Block.WHEAT.id
            || blockId == Block.SNOW.id
            || blockId == Block.POWERED_REPEATER.id;
    }

    /**
     * Blocks whose item is a different id entirely - a door block is placed by a door item, a repeater
     * block by a repeater item. The block id is not the thing to hand out; the item id is, and it is in
     * the list on its own.
     */
    public static boolean hasSeparateItem(final int blockId) {
        return blockId == Block.BED.id || blockId == Block.DOOR.id || blockId == Block.IRON_DOOR.id
            || blockId == Block.SIGN.id || blockId == Block.CAKE.id
            || blockId == Block.REPEATER.id || blockId == Block.SUGAR_CANE.id
            || blockId == Block.REDSTONE_WIRE.id;
    }

    /**
     * The item id a block hands over when it is picked, or {@code -1} for a block with no held form
     * at all.
     *
     * <p>{@link #isObtainable} answers whether an id may be handed over; this answers what to hand over
     * INSTEAD, which is the half pick-block needs. Both halves of a lit/unlit pair give the form that
     * can be placed, a block whose item is a separate id gives that item, and the fluids and piston
     * innards give nothing, because nothing is what a player could hold.
     *
     * <p>Metadata is the caller's business: a double slab picks as the slab it is made of, so the meta
     * carries across unchanged.
     */
    public static int pickedItemId(final int blockId) {
        if (blockId == Block.LIT_FURNACE.id) {
            return Block.FURNACE.id;
        }
        if (blockId == Block.LIT_REDSTONE_ORE.id) {
            return Block.REDSTONE_ORE.id;
        }
        if (blockId == Block.REDSTONE_TORCH.id) {
            return Block.LIT_REDSTONE_TORCH.id;   // the unlit copy is the state; the lit one is the item
        }
        if (blockId == Block.DOUBLE_SLAB.id) {
            return Block.SLAB.id;
        }
        if (blockId == Block.FARMLAND.id) {
            return Block.DIRT.id;
        }
        if (blockId == Block.REDSTONE_WIRE.id) {
            return Item.REDSTONE.id;
        }
        if (blockId == Block.DOOR.id) {
            return Item.WOODEN_DOOR.id;
        }
        if (blockId == Block.IRON_DOOR.id) {
            return Item.IRON_DOOR.id;
        }
        if (blockId == Block.BED.id) {
            return Item.BED.id;
        }
        if (blockId == Block.SIGN.id || blockId == Block.WALL_SIGN.id) {
            return Item.SIGN.id;
        }
        if (blockId == Block.CAKE.id) {
            return Item.CAKE.id;
        }
        if (blockId == Block.SUGAR_CANE.id) {
            return Item.SUGAR_CANE.id;
        }
        if (blockId == Block.REPEATER.id || blockId == Block.POWERED_REPEATER.id) {
            return Item.REPEATER.id;
        }
        if (blockId == Block.WHEAT.id) {
            return Item.SEEDS == null ? -1 : Item.SEEDS.id;   // a crop picks as what plants it
        }

        return isObtainable(blockId) ? blockId : -1;
    }

    /** Whether this id can be given to a player: an item, or a block that has one. */
    public static boolean isObtainable(final int id) {
        if (id <= 0 || id >= Item.ITEMS.length || Item.ITEMS[id] == null || HIDDEN_IDS.contains(id)) {
            return false;
        }
        if (id < Block.BLOCKS.length && Block.BLOCKS[id] != null) {
            return !isTechnicalBlock(id) && !hasSeparateItem(id);
        }
        return true;
    }
}
