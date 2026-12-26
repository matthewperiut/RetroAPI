package com.periut.retrotweaks.feature.inventory;

import com.periut.retroapi.gamemode.screen.CreativeScreenHandler;
import com.periut.retrotweaks.mixin.client.MinecraftAccessor;
import com.periut.retrotweaks.mixin.screen.SlotAccessor;

import net.minecraft.client.Minecraft;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.CraftingResultSlot;
import net.minecraft.screen.slot.Slot;

import java.util.ArrayList;
import java.util.List;

/**
 * Release 1.5+ double-click tricks, rebuilt from plain Beta clicks.
 *
 * <p>Modern {@code InventoryMenuScreen.mouseReleased} (1.12.2 Feather decompile) sends two click types
 * Beta's server does not know: {@code PICKUP_ALL} for a double-click and a {@code QUICK_MOVE} per
 * matching slot for a shift + double-click. Here both are sequences of ordinary left/shift clicks,
 * each one sent through {@code interactionManager.clickSlot}, so the server validates every step with
 * its usual action id and transaction confirm: nothing new on the wire, works on an unmodded server.
 * Every decision is taken from the client's copy of the slots after the previous click, which the
 * client has already simulated exactly as the server will.
 *
 * <p>Slots never touched (as a source or as the double-clicked slot):
 * <ul>
 *   <li>output slots: any slot that refuses its own stack ({@link Slot#canInsert} false), which covers
 *       {@link CraftingResultSlot}, the furnace output and modded result slots. Clicking a crafting
 *       output with a matching stack held crafts, so they are never collected from.
 *   <li>slots smaller than a full stack ({@link Slot#getMaxItemCount}), i.e. armour slots;
 *   <li>RetroAPI's creative picker and bin ({@link CreativeScreenHandler#isCreativeSlot}).
 * </ul>
 */
public final class ModernClicks {

	private ModernClicks() {}

	/** Modern's double-click window, {@code InventoryMenuScreen}: {@code l - lastButtonClickTime < 250L}. */
	public static final long DOUBLE_CLICK_MS = 250L;

	/** A slot whose stack can be put back into it, so a click on it never crafts or eats items. */
	public static boolean isOrdinarySlot(Slot slot) {
		if (slot == null || CreativeScreenHandler.isCreativeSlot(slot) || slot instanceof CraftingResultSlot) return false;
		ItemStack stack = slot.getStack();
		return stack == null || (slot.canInsert(stack) && slot.getMaxItemCount() >= stack.getMaxCount());
	}

	private static boolean accepts(Slot slot, ItemStack stack) {
		return isOrdinarySlot(slot) && slot.canInsert(stack) && slot.getMaxItemCount() >= stack.getMaxCount();
	}

	private static void click(Minecraft mc, ScreenHandler handler, Slot slot, boolean shift) {
		mc.interactionManager.clickSlot(handler.syncId, slot.id, 0, shift, mc.player);
	}

	/**
	 * Double-click with a stack on the cursor over the (now empty) slot it came from: sweep matching
	 * stacks onto the cursor until it is full. Modern {@code PICKUP_ALL}: partial stacks first, then
	 * full ones, lowest slot id first.
	 *
	 * <p>A stack that fits whole: left-click it (the cursor merges into the slot), left-click again
	 * (pick the lot up). One that does not: park the cursor in the empty double-clicked slot, pick the
	 * source up, top the parked stack up to full, drop the rest back in the source, pick the full stack
	 * up. The source keeps the remainder, as in modern.
	 */
	public static void collectToCursor(ScreenHandler handler, Slot clickedSlot) {
		Minecraft mc = MinecraftAccessor.retrotweaks$getInstance();
		ItemStack cursor = mc.player.inventory.getCursorStack();
		if (cursor == null || clickedSlot == null || clickedSlot.hasStack() || !accepts(clickedSlot, cursor)) return;

		int max = cursor.getMaxCount();
		for (int pass = 0; pass < 2; pass++) {
			for (Slot source : new ArrayList<>(handler.slots)) {
				cursor = mc.player.inventory.getCursorStack();
				if (cursor == null || cursor.count >= max) return;
				if (source == clickedSlot) continue;

				ItemStack stack = source.getStack();
				if (stack == null || !SlotHelper.isSameItem(stack, cursor) || !accepts(source, cursor)) continue;
				if (pass == 0 && stack.count >= max) continue;

				if (stack.count + cursor.count <= max) {
					click(mc, handler, source, false);
					if (mc.player.inventory.getCursorStack() != null) return; // the merge fell short: stop, nothing lost
					click(mc, handler, source, false);
				} else {
					if (clickedSlot.hasStack()) return;
					click(mc, handler, clickedSlot, false); // park the cursor
					click(mc, handler, source, false);      // pick the source up
					click(mc, handler, clickedSlot, false); // top the parked stack up to full
					if (mc.player.inventory.getCursorStack() != null) {
						click(mc, handler, source, false);  // remainder back where it came from
					}
					click(mc, handler, clickedSlot, false); // full stack onto the cursor
					return;
				}
			}
		}
	}

	/**
	 * Shift + double-click: shift-click every stack of {@code template}'s kind that sits in the same
	 * inventory as {@code clickedSlot}, sending them all to the other side. Modern's loop over
	 * {@code menu.slots} with {@code slot.inventory == clickedSlot.inventory}. The cursor is never
	 * touched (a Beta shift-click ignores it), so this works while holding a stack.
	 *
	 * <p>The survival inventory's player slots are one inventory but two shift-click sections (main
	 * grid and hotbar move into each other), so there only the clicked section is swept; otherwise the
	 * items would just swap rows.
	 *
	 * @param shiftClick sends one shift-click on a slot, routed like a normal shift-click would be.
	 */
	public static void moveAllOfKind(ScreenHandler handler, Slot clickedSlot, ItemStack template, java.util.function.Consumer<Slot> shiftClick) {
		if (clickedSlot == null || template == null || !isOrdinarySlot(clickedSlot)) return;
		Inventory inventory = ((SlotAccessor) clickedSlot).retrotweaks$getInventory();

		List<Slot> targets = new ArrayList<>();
		for (Slot slot : handler.slots) {
			ItemStack stack = slot.getStack();
			if (stack == null || !stack.isItemEqual(template) || !isOrdinarySlot(slot)) continue;
			if (((SlotAccessor) slot).retrotweaks$getInventory() != inventory) continue;
			if (handler instanceof PlayerScreenHandler && playerSection(slot.id) != playerSection(clickedSlot.id)) continue;
			targets.add(slot);
		}
		for (Slot slot : targets) {
			ItemStack stack = slot.getStack();
			if (stack != null && stack.isItemEqual(template)) shiftClick.accept(slot);
		}
	}

	/**
	 * MouseTweaks' left-drag pickup: the drag crossed {@code slot}, which holds the kind of stack the drag
	 * started with ({@code template}); move as much of it onto the cursor as fits.
	 */
	public static void dragPickUp(Minecraft mc, ScreenHandler handler, Slot slot, ItemStack template) {
		ItemStack cursorStack = mc.player.inventory.getCursorStack();
		ItemStack slotItem = slot.getStack();
		if (slotItem == null) return;
		// Other component data: a click would swap the two stacks, not merge them.
		if (cursorStack != null && !SlotHelper.isSameItem(slotItem, cursorStack)) return;
		if (cursorStack == null) {
			click(mc, handler, slot, false);
		} else if (cursorStack.count < template.getMaxCount()) {
			int amountAbleToPickUp = template.getMaxCount() - cursorStack.count;
			int amountInSlot = slotItem.count;

			if (amountInSlot <= amountAbleToPickUp) {
				click(mc, handler, slot, false);
				click(mc, handler, slot, false);
			} else if (mc.world != null && mc.world.isRemote) {
				// On a server the swap below would only happen on this screen: the server never hears of it,
				// and the next click on either stack is rejected (whole window resent). Do it with clicks,
				// parking the cursor in an empty slot: park, pick the slot up, top the parked stack up to
				// full, drop the remainder back, pick the full stack up.
				Slot park = null;
				for (Object o : handler.slots) {
					Slot s = (Slot) o;
					if (!s.hasStack() && accepts(s, cursorStack)) { park = s; break; }
				}
				if (park == null) return; // nowhere to park: leave the slot alone rather than desync
				click(mc, handler, park, false);
				click(mc, handler, slot, false);
				click(mc, handler, park, false);
				if (mc.player.inventory.getCursorStack() != null) click(mc, handler, slot, false);
				click(mc, handler, park, false);
			} else if (accepts(slot, cursorStack)) {
				// The click fills the slot; swap the full stack with the remainder. Not on a slot that refuses
				// items (a crafting result): the remainder written into it would be lost.
				click(mc, handler, slot, false);

				slotItem = slot.getStack();
				slot.setStack(mc.player.inventory.getCursorStack());
				mc.player.inventory.setCursorStack(slotItem);
			}
		}
	}

	/** {@link PlayerScreenHandler}: 0 result, 1-4 grid, 5-8 armour, 9-35 main, 36-44 hotbar. */
	private static int playerSection(int id) {
		return id >= 36 ? 2 : id >= 9 ? 1 : 0;
	}
}
