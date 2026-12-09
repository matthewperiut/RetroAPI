package com.periut.retroapi.gamemode.screen;

import com.periut.retroapi.gamemode.CreativeSync;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

import java.util.Arrays;
import java.util.List;

/**
 * The creative inventory's container - a port of modern's {@code ItemPickerMenu}.
 *
 * <p>A real {@link ScreenHandler} with real {@link Slot}s, so vanilla draws the slots, carries the
 * cursor stack and draws the tooltips, and the hotbar is the player's actual hotbar.
 *
 * <p>Slot geometry is modern's: 45 picker slots at {@code (9, 18)} on an 18-pixel pitch, the hotbar
 * at {@code y=112}, the destroy slot at {@code (173, 112)}. Picker slots are bottomless: taking from
 * one hands out a <em>copy</em> and leaves the slot as it was.
 */
public class CreativeScreenHandler extends ScreenHandler {

    public static final int PICKER_SLOTS = 45;
    private static final int COLUMNS = 9;
    private static final int SLOT = 18;

    /** The 45 visible picker slots. Refilled whenever the tab or the scroll position changes. */
    private final CreativeInventory picker = new CreativeInventory(PICKER_SLOTS);
    /** Modern's destroy slot: anything dropped here is gone. */
    private final CreativeInventory destroy = new CreativeInventory(1);

    private final PlayerEntity player;

    /** Which player-inventory index each slot id maps to, or -1. Rebuilt with the slot list. */
    private int[] inventoryIndexBySlot = new int[0];
    private int destroySlotId = -1;
    /** One past the last of the layout's own player slots: the hotbar ends here, before the bin and any mod's slots. */
    private int playerSlotsEnd;
    private boolean inventoryTab;

    public CreativeScreenHandler(final PlayerEntity player) {
        this.player = player;
        showPicker();
    }

    /** The item-picking layout: 45 bottomless slots and the player's hotbar. */
    public void showPicker() {
        inventoryTab = false;
        slots.clear();

        for (int row = 0; row < 5; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                addSlot(new PickerSlot(picker, row * COLUMNS + column, 9 + column * SLOT, 18 + row * SLOT));
            }
        }

        final PlayerInventory inventory = player.inventory;
        for (int slot = 0; slot < COLUMNS; slot++) {
            addSlot(new Slot(inventory, slot, 9 + slot * SLOT, 112));
        }

        finishLayout();
    }

    /**
     * Modern's inventory tab, at modern's own coordinates: armour in a block at
     * {@code (54 + col*54, 6 + row*27)}, the three storage rows from {@code (9, 54)}, the hotbar at
     * {@code y=112}. Beta's player inventory indexes armour at 36..39, after the 36 main slots, boots
     * first: index 39 is the helmet, 36 the boots. Modern's order is helmet, chestplate (left column),
     * leggings, boots (right column), so armour position {@code k} (0 = helmet) is index {@code 39 - k}.
     */
    public void showInventory() {
        inventoryTab = true;
        slots.clear();

        final PlayerInventory inventory = player.inventory;
        for (int armour = 0; armour < 4; armour++) {
            addSlot(new ArmorSlot(inventory, 39 - armour, armour, 54 + (armour / 2) * 54, 6 + (armour % 2) * 27));
        }
        for (int index = 9; index < 36; index++) {
            final int position = index - 9;
            addSlot(new Slot(inventory, index, 9 + (position % 9) * SLOT, 54 + (position / 9) * SLOT));
        }
        for (int slot = 0; slot < COLUMNS; slot++) {
            addSlot(new Slot(inventory, slot, 9 + slot * SLOT, 112));
        }

        finishLayout();
    }

    /** Adds the destroy slot where modern has one, and rebuilds the slot id -> inventory index table. */
    private void finishLayout() {
        playerSlotsEnd = slots.size();
        // The bin exists only on the inventory tab, as in modern (the item panel's texture draws none).
        // A DestroySlot, not a plain Slot: a plain one refuses stacks it cannot stack onto, and the
        // bin must never refuse.
        destroySlotId = -1;
        if (inventoryTab) {
            addSlot(new DestroySlot(destroy, 0, 173, 112));
            destroySlotId = slots.size() - 1;
        }

        inventoryIndexBySlot = new int[slots.size()];
        Arrays.fill(inventoryIndexBySlot, -1);

        // Every slot that is neither picker nor bin is the player's; this table is how a click on
        // one gets reported to the server.
        int inventorySlot = 0;
        for (int id = 0; id < slots.size(); id++) {
            if (id == destroySlotId || getSlot(id) instanceof PickerSlot) {
                continue;
            }
            inventoryIndexBySlot[id] = inventoryIndexAt(inventorySlot++);
        }
    }

    /** The player-inventory index of the nth player slot, in the order the layouts add them. */
    private int inventoryIndexAt(final int ordinal) {
        if (!inventoryTab) {
            return ordinal;                       // picker layout: nine hotbar slots, 0..8
        }
        if (ordinal < 4) {
            return 39 - ordinal;                  // armour, helmet first
        }
        if (ordinal < 31) {
            return 9 + (ordinal - 4);             // storage
        }
        return ordinal - 31;                      // hotbar
    }

    public boolean isInventoryTab() {
        return inventoryTab;
    }

    /** Puts the visible page of items into the picker slots. */
    public void setContents(final List<ItemStack> stacks, final int firstIndex) {
        for (int index = 0; index < PICKER_SLOTS; index++) {
            final int source = firstIndex + index;
            picker.setStack(index, source >= 0 && source < stacks.size() ? stacks.get(source).copy() : null);
        }
    }

    @Override
    public boolean canUse(final PlayerEntity player) {
        return true;
    }

    /**
     * Vanilla's click handling, except the picker is bottomless and the destroy slot swallows whatever
     * lands in it. Changes to the player's own inventory are sent to the server (modern's
     * {@code ServerboundSetCreativeModeSlotPacket}), which re-checks that the sender is in creative.
     */
    @Override
    public ItemStack onSlotClick(final int slotId, final int button, final boolean shift, final PlayerEntity clicker) {
        if (slotId >= 0 && slotId < slots.size() && getSlot(slotId) instanceof PickerSlot) {
            return clickPicker(getSlot(slotId).getStack(), button, shift, clicker.inventory);
        }

        if (destroySlotId >= 0 && slotId == destroySlotId) {
            // As in modern, a shift-click on the bin empties the whole inventory, not just the cursor.
            if (shift) {
                clearInventory();
            } else {
                clicker.inventory.setCursorStack(null);
            }
            return null;
        }

        final ItemStack result = super.onSlotClick(slotId, button, shift, clicker);
        syncPlayerInventory(slotId);
        return result;
    }

    /**
     * A click on a bottomless slot - modern's {@code slot.container == CONTAINER} branch of
     * {@code CreativeModeInventoryScreen.slotClicked}.
     *
     * <p>Empty cursor: a plain click takes <em>the picker stack's own count</em> (one), shift a full
     * stack. Holding the same item: left adds one (shift fills it), right takes one off. Holding
     * anything else, the picker is a bin: left discards the lot, right a single item.
     */
    private ItemStack clickPicker(final ItemStack template, final int button, final boolean shift,
                                  final PlayerInventory inventory) {
        final ItemStack cursor = inventory.getCursorStack();

        if (cursor != null && template != null && cursor.isItemEqual(template)) {
            if (button == 0) {
                if (shift) {
                    cursor.count = cursor.getMaxCount();
                } else if (cursor.count < cursor.getMaxCount()) {
                    cursor.count++;
                }
            } else {
                shrinkCursor(inventory);
            }
            return null;
        }

        if (cursor == null) {
            if (template == null) {
                return null;
            }
            final ItemStack taken = template.copy();
            taken.count = shift ? taken.getMaxCount() : template.count;
            inventory.setCursorStack(taken);
            return null;
        }

        if (button == 0) {
            inventory.setCursorStack(null);
        } else {
            shrinkCursor(inventory);
        }
        return null;
    }

    private static void shrinkCursor(final PlayerInventory inventory) {
        final ItemStack cursor = inventory.getCursorStack();
        if (cursor != null && --cursor.count <= 0) {
            inventory.setCursorStack(null);
        }
    }

    /**
     * Modern's SWAP: with the pointer over a picker slot, a number key puts a <em>full</em> stack of
     * that item into the matching hotbar slot - {@code setItem(buttonNum, copyWithCount(max))}.
     *
     * @return whether the key did anything, so the screen can leave it to vanilla if not
     */
    public boolean swapToHotbar(final int slotId, final int hotbarIndex) {
        if (slotId < 0 || slotId >= slots.size() || hotbarIndex < 0 || hotbarIndex >= COLUMNS) {
            return false;
        }

        if (getSlot(slotId) instanceof PickerSlot) {
            final ItemStack template = getSlot(slotId).getStack();
            if (template == null) {
                return false;
            }

            final ItemStack given = template.copy();
            given.count = given.getMaxCount();
            player.inventory.setStack(hotbarIndex, given);
            sync(hotbarIndex);
            return true;
        }

        // One of the player's own slots: modern does a plain swap rather than a copy, so an empty
        // hovered slot swaps too, and the target hotbar slot's old stack goes where the hovered one was.
        if (slotId == destroySlotId || slotId >= inventoryIndexBySlot.length) {
            return false;
        }
        final int index = inventoryIndexBySlot[slotId];
        if (index < 0) {
            return false;
        }
        if (index == hotbarIndex) {
            return true;   // already there; handled, with nothing to do
        }
        // An armour slot only takes the piece that fits it (an empty hotbar slot swaps in fine).
        final ItemStack incoming = player.inventory.getStack(hotbarIndex);
        if (incoming != null && !getSlot(slotId).canInsert(incoming)) {
            return true;   // handled by refusing, as modern does
        }

        final ItemStack held = player.inventory.getStack(hotbarIndex);
        player.inventory.setStack(hotbarIndex, player.inventory.getStack(index));
        player.inventory.setStack(index, held);
        sync(hotbarIndex);
        sync(index);
        return true;
    }

    /** Tells the server what an inventory index now holds, by index rather than by slot id. */
    private void sync(final int inventoryIndex) {
        final CreativeSync sync = CreativeSync.Holder.get();
        if (sync != null) {
            sync.setSlot(inventoryIndex, player.inventory.getStack(inventoryIndex));
        }
    }

    /** Modern's shift-click on the bin: every slot of the player's inventory emptied, armour included. */
    private void clearInventory() {
        final PlayerInventory inventory = player.inventory;
        final CreativeSync sync = CreativeSync.Holder.get();

        for (int index = 0; index < inventory.size(); index++) {
            if (inventory.getStack(index) == null) {
                continue;
            }
            inventory.setStack(index, null);
            if (sync != null) {
                sync.setSlot(index, null);
            }
        }
    }

    /**
     * Shift-click, as in modern: on an item tab the picker is a bin, so shift-clicking one of your own
     * slots <em>destroys</em> its stack; on the inventory tab it moves the stack between the hotbar and
     * the three storage rows.
     */
    @Override
    public ItemStack quickMove(final int slotId) {
        if (slotId < 0 || slotId >= slots.size()) {
            return null;
        }
        final Slot slot = getSlot(slotId);
        if (slot == null || !slot.hasStack() || slot instanceof PickerSlot || slotId == destroySlotId) {
            return null;
        }

        if (!inventoryTab) {
            slot.setStack(null);
            slot.markDirty();
            syncPlayerInventory(slotId);
            return null;
        }

        // Hotbar <-> storage: the hotbar is the last nine player slots, everything from 4 up to it is storage.
        // Counted from the layout's own end, not the list's, so slots a mod appends after the bin (Simple
        // Backpack's) do not shift it.
        final int firstHotbar = playerSlotsEnd - COLUMNS;
        final ItemStack moving = slot.getStack();
        final ItemStack before = moving.copy();

        // As in modern, wearable pieces go to their own empty armour slot first. Beta's insertItem
        // ignores canInsert, so this is done here, one slot at a time, through the slot's own check.
        final int armourTarget = slot instanceof ArmorSlot ? -1 : emptyArmorSlotFor(moving);

        if (armourTarget >= 0) {
            final ItemStack worn = moving.split(1);
            getSlot(armourTarget).setStack(worn);
        } else if (slotId >= firstHotbar) {
            insertItem(moving, 4, firstHotbar, false);
        } else {
            insertItem(moving, firstHotbar, firstHotbar + COLUMNS, false);
        }

        if (moving.count == 0) {
            slot.setStack(null);
        }
        slot.markDirty();

        // Both ends of the move have to reach the server.
        for (int id = 0; id < slots.size(); id++) {
            syncPlayerInventory(id);
        }
        return before;
    }

    /** The id of an empty armour slot that accepts {@code stack}, or -1. Inventory tab only. */
    private int emptyArmorSlotFor(final ItemStack stack) {
        for (int id = 0; id < slots.size(); id++) {
            final Slot slot = getSlot(id);
            if (slot instanceof ArmorSlot && !slot.hasStack() && slot.canInsert(stack)) {
                return id;
            }
        }
        return -1;
    }

    /**
     * Tells the server what a player-inventory slot now holds. Keyed off the slot id because beta's
     * {@code Slot} keeps its index private.
     */
    private void syncPlayerInventory(final int slotId) {
        if (slotId >= 0 && slotId < inventoryIndexBySlot.length && inventoryIndexBySlot[slotId] >= 0) {
            sync(inventoryIndexBySlot[slotId]);
        }
    }

    /**
     * True for a slot this screen owns outright: a bottomless picker template, or the bin.
     *
     * <p>For code that patches container screens generically: the player's own slots here behave as
     * they do anywhere else, so only these two need standing down for - a picker MINTS a stack rather
     * than moving one, and the bin destroys whatever it is given.
     */
    public static boolean isCreativeSlot(final Slot slot) {
        return slot instanceof PickerSlot || slot instanceof DestroySlot;
    }

    /**
     * An armour slot of the inventory tab: vanilla {@code PlayerScreenHandler}'s anonymous slot. It
     * holds one item and takes only an {@link ArmorItem} whose {@code equipmentSlot} matches (which
     * covers every modded piece built on it, {@code RetroArmor} included), or a pumpkin on the head.
     */
    public static final class ArmorSlot extends Slot {
        /** 0 helmet, 1 chestplate, 2 leggings, 3 boots: {@link ArmorItem#equipmentSlot}'s numbering. */
        public final int armorType;

        private ArmorSlot(final Inventory inventory, final int index, final int armorType, final int x, final int y) {
            super(inventory, index, x, y);
            this.armorType = armorType;
        }

        @Override
        public int getMaxItemCount() {
            return 1;
        }

        @Override
        public boolean canInsert(final ItemStack stack) {
            if (stack == null || stack.getItem() == null) {
                return false;
            }
            if (stack.getItem() instanceof ArmorItem) {
                return ((ArmorItem) stack.getItem()).equipmentSlot == armorType;
            }
            return stack.getItem().id == Block.PUMPKIN.id && armorType == 0;
        }
    }

    /** The bin: takes anything, keeps nothing. */
    private static final class DestroySlot extends Slot {
        private DestroySlot(final Inventory inventory, final int index, final int x, final int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(final ItemStack stack) {
            return true;
        }

        @Override
        public void setStack(final ItemStack stack) {
            // Swallow it. Nothing is ever stored, so the slot always draws empty and always accepts.
        }
    }

    /** A picker slot: shows an item, never runs out, and refuses anything put into it. */
    private static final class PickerSlot extends Slot {
        private PickerSlot(final Inventory inventory, final int index, final int x, final int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(final ItemStack stack) {
            return false;
        }
    }

    /** A plain array-backed container; beta has no {@code SimpleContainer}. */
    public static final class CreativeInventory implements Inventory {
        private final ItemStack[] stacks;

        CreativeInventory(final int size) {
            this.stacks = new ItemStack[size];
        }

        @Override
        public int size() {
            return stacks.length;
        }

        @Override
        public ItemStack getStack(final int slot) {
            return slot >= 0 && slot < stacks.length ? stacks[slot] : null;
        }

        @Override
        public ItemStack removeStack(final int slot, final int amount) {
            return null;
        }

        @Override
        public void setStack(final int slot, final ItemStack stack) {
            if (slot >= 0 && slot < stacks.length) {
                stacks[slot] = stack;
            }
        }

        @Override
        public String getName() {
            return "Creative";
        }

        @Override
        public int getMaxCountPerStack() {
            return 64;
        }

        @Override
        public void markDirty() {
        }

        @Override
        public boolean canPlayerUse(final PlayerEntity player) {
            return true;
        }
    }
}
