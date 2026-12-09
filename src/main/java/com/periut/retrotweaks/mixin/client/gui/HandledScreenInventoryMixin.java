/*
 * Ported from InventoryTweaks by Telvarost, which itself merged MouseTweaks. Smelting/fuel lookups
 * are vanilla ones so this works with no API installed.
 */
package com.periut.retrotweaks.mixin.client.gui;

import com.periut.retroapi.gamemode.screen.CreativeScreenHandler;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.inventory.ModernClicks;
import com.periut.retrotweaks.feature.inventory.PriorityShiftClick;
import com.periut.retrotweaks.feature.inventory.SlotHelper;
import com.periut.retrotweaks.feature.inventory.WheelTweak;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.gui.screen.ingame.FurnaceScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.ArmorItem;
import net.minecraft.screen.slot.CraftingResultSlot;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.screen.DispenserScreenHandler;
import net.minecraft.screen.FurnaceScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;

import static java.lang.Math.abs;
import net.minecraft.screen.ScreenHandler;

@Environment(EnvType.CLIENT)
@Mixin(HandledScreen.class)
public abstract class HandledScreenInventoryMixin extends Screen {

	@Shadow
	protected int backgroundWidth;

	@Shadow
	protected int backgroundHeight;

	@Shadow
	public ScreenHandler handler;

	@Shadow
	protected abstract Slot getSlotAt(int x, int y);

	@Shadow
	protected abstract boolean isPointOverSlot(Slot slot, int x, int Y);

	@Unique private Slot slot;

	@Unique Slot lastRMBSlot = null;

	@Unique Slot lastLMBSlot = null;

	@Unique int lastRMBSlotId = -1;

	@Unique int lastLMBSlotId = -1;

	@Unique
	private ItemStack leftClickMouseTweaksPersistentStack = null;

	@Unique
	private ItemStack leftClickPersistentStack = null;

	@Unique
	private ItemStack rightClickPersistentStack = null;

	@Unique
	private boolean isLeftClickDragMouseTweaksStarted = false;

	@Unique
	private boolean isLeftClickDragStarted = false;

	@Unique
	private boolean isRightClickDragStarted = false;

	@Unique
	private final List<Slot> leftClickHoveredSlots = new ArrayList<>();

	@Unique final List<Slot> rightClickHoveredSlots = new ArrayList<>();

	@Unique Integer leftClickItemAmount;

	@Unique Integer rightClickItemAmount;

	@Unique final List<Integer> leftClickExistingAmount = new ArrayList<>();

	@Unique final List<Integer> rightClickExistingAmount = new ArrayList<>();

	@Unique List<Integer> leftClickAmountToFillPersistent = new ArrayList<>();

	/**
	 * True for the slots RetroAPI's creative screen owns outright: bottomless picker templates and the
	 * bin (see {@code CreativeScreenHandler.isCreativeSlot}). Every tweak here sends {@code clickSlot}
	 * as a MOVE, but a picker slot mints a stack per click and the bin destroys what it is handed, so
	 * a drag across them would conjure or delete items.
	 *
	 * <p>Checked per SLOT, not per screen: the player-inventory part of the creative screen is an
	 * ordinary inventory and keeps every tweak.
	 */
	@Unique
	private boolean retrotweaks$creativeOwns(Slot candidate) {
		return candidate != null && CreativeScreenHandler.isCreativeSlot(candidate);
	}

	@Unique private static boolean retrotweaks$shiftDown() {
		return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
	}

	@Unique private void retrotweaks$click(int slotId, int button, boolean shift) {
		this.minecraft.interactionManager.clickSlot(this.handler.syncId, slotId, button, shift, this.minecraft.player);
	}

	/** Modern's double-click state: the last press's slot, time and button ({@code InventoryMenuScreen}). */
	@Unique private Slot retrotweaks$lastPressSlot;
	@Unique private long retrotweaks$lastPressTime;
	@Unique private int retrotweaks$lastPressButton = -1;
	/** Modern's {@code shiftClickedItem}: what the last shift-click landed on, the shift + double-click template. */
	@Unique private ItemStack retrotweaks$shiftClickedItem;
	/** True for this press when it completes a double-click. */
	@Unique private boolean retrotweaks$doubleClicking;

	@Unique private static boolean retrotweaks$ctrlDown() {
		return Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	protected void retrotweaks$mouseClicked(int mouseX, int mouseY, int button, CallbackInfo ci) {
		Slot clickedSlot = this.getSlotAt(mouseX, mouseY);

		long now = System.currentTimeMillis();
		retrotweaks$doubleClicking = clickedSlot != null
			&& clickedSlot == retrotweaks$lastPressSlot
			&& button == retrotweaks$lastPressButton
			&& now - retrotweaks$lastPressTime < ModernClicks.DOUBLE_CLICK_MS;
		retrotweaks$lastPressSlot = clickedSlot;
		retrotweaks$lastPressTime = now;
		retrotweaks$lastPressButton = button;

		if (retrotweaks$creativeOwns(clickedSlot)) return;
		retrotweaks$beginLeftClickDragMouseTweaks(button, clickedSlot);

		if (retrotweaks$handleClick(mouseX, mouseY, button, clickedSlot)) {
			/** - Still let vanilla handle a click on a button widget */
			super.mouseClicked(mouseX, mouseY, button);
			ci.cancel();
		}
	}

	/** Runs each click shortcut in priority order; true once one has claimed the click. */
	@Unique private boolean retrotweaks$handleClick(int mouseX, int mouseY, int button, Slot clickedSlot) {
		if (clickedSlot instanceof CraftingResultSlot) {
			if (Config.INVENTORY.crafting.ctrlClickCrafting && retrotweaks$handleCtrlClickCrafting(button, clickedSlot)) return true;
			if (Config.INVENTORY.crafting.rightClickCrafting && retrotweaks$handleRightClickCrafting(mouseX, mouseY, button, clickedSlot)) return true;
			if (Config.INVENTORY.crafting.shiftClickCrafting && retrotweaks$handleShiftClickCrafting(mouseX, mouseY, button, clickedSlot)) return true;
		}

		if (button == 0 && retrotweaks$handleDoubleClick(clickedSlot)) return true;

		if (minecraft.currentScreen instanceof InventoryScreen) {
			if (Config.INVENTORY.modern.shiftClickIntoArmorSlots && retrotweaks$handleShiftClickIntoArmorSlots(button, clickedSlot)) return true;
		} else if (minecraft.currentScreen instanceof FurnaceScreen) {
			if (Config.INVENTORY.modern.shiftClickIntoFurnaces && retrotweaks$handleShiftClickIntoFurnace(button, clickedSlot)) return true;
		}

		boolean isClientOnServer = minecraft.world.isRemote;

		if (button == 1) {
			/** - A right click first cancels a Left-click + Drag in progress */
			if (retrotweaks$cancelLeftClickDrag(isClientOnServer)) return true;
			return Config.INVENTORY.drag.rightClickDrag && retrotweaks$handleRightClick(clickedSlot);
		}

		if (button != 0) return false;

		/** - A left click first cancels a Right-click + Drag in progress */
		if (retrotweaks$cancelRightClickDrag(isClientOnServer)) return true;

		ItemStack cursorStack = minecraft.player.inventory.getCursorStack();
		if (cursorStack != null) {
			return Config.INVENTORY.drag.leftClickDrag && retrotweaks$handleLeftClickWithItem(cursorStack, clickedSlot, isClientOnServer);
		}

		/** - Glass Inventory Tweaks' priority-routed [Shift-Click] */
		if (Config.INVENTORY.modern.prioritySlotShiftClick && retrotweaks$isPriorityShiftClickEligible(clickedSlot)) {
			return PriorityShiftClick.shiftClick(clickedSlot, handler);
		}
		return retrotweaks$handleLeftClickWithoutItem(clickedSlot);
	}

	/**
	 * Arms MouseTweaks' Left-Click + Drag on the press itself, before any shortcut can claim (and
	 * cancel) the click - otherwise a shift-drag dies when its first click lands on a slot one of them
	 * took, e.g. a chest slot handled by priority [Shift-Click].
	 */
	@Unique private void retrotweaks$beginLeftClickDragMouseTweaks(int button, Slot clickedSlot) {
		isLeftClickDragMouseTweaksStarted = false;

		if (button != 0 || minecraft.player.inventory.getCursorStack() != null) return;

		isLeftClickDragMouseTweaksStarted = true;

		/** - With shift held the drag shift-clicks whatever it crosses, so it remembers no item;
		 *    without it the drag only sweeps up more of the item the first click picked up. */
		leftClickMouseTweaksPersistentStack = (!retrotweaks$shiftDown() && clickedSlot != null) ? clickedSlot.getStack() : null;

		/** - Whichever handler claims the click deals with the pressed slot, so the drag must not
		 *    act on it again while the mouse is still inside it. */
		lastLMBSlot = clickedSlot;
		lastLMBSlotId = (clickedSlot != null) ? clickedSlot.id : -1;
	}

	@Unique private boolean retrotweaks$handleCtrlClickCrafting(int button, Slot clickedSlot) {
		boolean isCtrlKeyDown = (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL));
		if (!isCtrlKeyDown || !clickedSlot.hasStack()) return false;

		int maxStackSize = clickedSlot.getStack().getMaxCount();
		int numCrafted = 0;
		for (int craftingAttempts = 0; craftingAttempts < 256 && clickedSlot.hasStack() && numCrafted < maxStackSize; craftingAttempts++) {
			numCrafted += clickedSlot.getStack().count;
			retrotweaks$click(clickedSlot.id, button, true);
		}
		return true;
	}

	@Unique private boolean retrotweaks$handleRightClickCrafting(int mouseX, int mouseY, int button, Slot clickedSlot) {
		/** - With shift held, leave it to shift-click crafting */
		if (button != 1 || !clickedSlot.hasStack() || retrotweaks$shiftDown()) return false;

		int maxStackSize = clickedSlot.getStack().getMaxCount();
		int numCrafted = 0;
		for (int craftingAttempts = 0; craftingAttempts < 256 && clickedSlot.hasStack() && numCrafted < maxStackSize; craftingAttempts++) {
			numCrafted += clickedSlot.getStack().count;
			retrotweaks$internalMouseClicked(mouseX, mouseY, button);
		}
		return true;
	}

	@Unique private boolean retrotweaks$handleShiftClickCrafting(int mouseX, int mouseY, int button, Slot clickedSlot) {
		if (!retrotweaks$shiftDown() || !clickedSlot.hasStack()) return false;

		int itemId = clickedSlot.getStack().itemId;
		for (int craftingAttempts = 0; craftingAttempts < 256; craftingAttempts++) {
			if (!clickedSlot.hasStack()
					|| (Config.INVENTORY.crafting.stopShiftClickWhenItemChanges && itemId != clickedSlot.getStack().itemId)) {
				break;
			}
			retrotweaks$internalMouseClicked(mouseX, mouseY, button);
		}
		return true;
	}

	@Unique private boolean retrotweaks$handleShiftClickIntoArmorSlots(int button, Slot clickedSlot) {
		if (!retrotweaks$shiftDown() || null == clickedSlot || !clickedSlot.hasStack()) return false;

		/** - Handler slots 5-8 are the armor slots, helmet first */
		List<?> slots = ((InventoryScreen) minecraft.currentScreen).handler.slots;
		for (int armorSlot = 5; armorSlot <= 8; armorSlot++) {
			if (clickedSlot == slots.get(armorSlot)) return false;
		}

		ItemStack slotStack = clickedSlot.getStack();
		int shiftToSlot = -1;
		boolean isPumpkin = false;

		if (slotStack.getItem() instanceof ArmorItem armor) {
			if (0 <= armor.equipmentSlot && armor.equipmentSlot <= 3) {
				shiftToSlot = 5 + armor.equipmentSlot;
			}
		} else if (Block.PUMPKIN.id == slotStack.itemId) {
			shiftToSlot = 5;
			isPumpkin = true;
		}

		if (shiftToSlot < 0 || ((Slot) slots.get(shiftToSlot)).hasStack()) return false;

		boolean cursorHeld = null != minecraft.player.inventory.getCursorStack();
		retrotweaks$click(clickedSlot.id, button, false);
		retrotweaks$click(((Slot) slots.get(shiftToSlot)).id, button, false);
		if (cursorHeld) {
			retrotweaks$click(clickedSlot.id, button, false);
		} else if (isPumpkin) {
			retrotweaks$click(clickedSlot.id, button, false);
		}

		if (isPumpkin) {
			retrotweaks$click(clickedSlot.id, button, true);
		}

		return true;
	}

	@Unique private boolean retrotweaks$handleShiftClickIntoFurnace(int button, Slot clickedSlot) {
		if (!retrotweaks$shiftDown() || null == clickedSlot || !clickedSlot.hasStack()) return false;

		List<?> slots = ((FurnaceScreen) minecraft.currentScreen).handler.slots;
		if (clickedSlot == slots.get(0) || clickedSlot == slots.get(1) || clickedSlot == slots.get(2)) return false;

		try {
			ItemStack slotStack = clickedSlot.getStack();
			int shiftToSlot;

			// Smeltable goes to the input slot (0), fuel to the fuel slot (1). If it belongs but there
			// is no room, still claim the click so vanilla's shift-click does not fling the stack
			// somewhere unhelpful.
			if (null != SlotHelper.getSmeltingResult(slotStack)) {
				shiftToSlot = 0;
			} else if (0 < SlotHelper.getFuelTime(slotStack)) {
				shiftToSlot = 1;
			} else {
				return false;
			}

			Slot target = (Slot) slots.get(shiftToSlot);
			if (0 > SlotHelper.canItemFitInSlot(slotStack, target)) return true;

			boolean cursorHeld = null != minecraft.player.inventory.getCursorStack();
			retrotweaks$click(clickedSlot.id, button, false);
			retrotweaks$click(target.id, button, false);
			if (cursorHeld || null != minecraft.player.inventory.getCursorStack()) {
				retrotweaks$click(clickedSlot.id, button, false);
			}

			return true;
		} catch (Exception ex) {
			return false;
		}
	}

	/**
	 * Modern's double-click tricks ({@code InventoryMenuScreen.mouseReleased}, 1.12.2), as plain Beta
	 * clicks through {@link ModernClicks}. Also records the shift-click template on a first press.
	 *
	 * <ul>
	 *   <li>double-click (stack on the cursor, back over its now-empty slot): collect matching stacks;
	 *   <li>shift + double-click (stack on the cursor, over a stack): every stack of the kind the first
	 *       shift-click hit, in that slot's inventory, is shift-clicked to the other side.
	 * </ul>
	 * Like modern, the double-click only arms while a stack is held - a first click that leaves the
	 * cursor empty (modern zeroes {@code lastButtonClickTime} on release) does not count - so quickly
	 * shift-clicking one slot twice is still two ordinary shift-clicks. Ctrl is left alone: Ctrl(+Shift)
	 * clicks belong to Inventory Tweaks' shortcuts and NEI.
	 */
	@Unique private boolean retrotweaks$handleDoubleClick(Slot clickedSlot) {
		if (clickedSlot == null || retrotweaks$ctrlDown()) return false;
		boolean shift = retrotweaks$shiftDown();
		boolean held = minecraft.player.inventory.getCursorStack() != null;

		if (retrotweaks$doubleClicking && held && ModernClicks.isOrdinarySlot(clickedSlot)) {
			retrotweaks$doubleClicking = false;
			retrotweaks$lastPressTime = 0L;
			if (shift && Config.INVENTORY.modern.shiftDoubleClickMoveAll
					&& retrotweaks$shiftClickedItem != null
					&& !(handler instanceof CreativeScreenHandler)) {
				ItemStack template = retrotweaks$shiftClickedItem;
				ModernClicks.moveAllOfKind(handler, clickedSlot, template, target -> retrotweaks$shiftClickOne(target));
				retrotweaks$resetLeftClickDragVariables();
				return true;
			}
			if (!shift && Config.INVENTORY.modern.doubleClickCollect && !clickedSlot.hasStack()) {
				ModernClicks.collectToCursor(handler, clickedSlot);
				retrotweaks$resetLeftClickDragVariables();
				return true;
			}
		}

		if (shift) {
			retrotweaks$shiftClickedItem = clickedSlot.hasStack() ? clickedSlot.getStack().copy() : null;
		}
		return false;
	}

	/** One shift-click of a shift + double-click, routed like a normal shift-click on that slot. */
	@Unique private void retrotweaks$shiftClickOne(Slot target) {
		if (minecraft.player.inventory.getCursorStack() == null
				&& Config.INVENTORY.modern.prioritySlotShiftClick
				&& retrotweaks$isPriorityShiftClickEligible(target)) {
			PriorityShiftClick.shiftClick(target, handler);
		} else {
			retrotweaks$click(target.id, 0, true);
		}
	}

	@Unique private void retrotweaks$internalMouseClicked(int mouseX, int mouseY, int button) {
		super.mouseClicked(mouseX, mouseY, button);
		if (button == 0 || button == 1) {
			Slot var4 = this.getSlotAt(mouseX, mouseY);
			int var5 = (this.width - this.backgroundWidth) / 2;
			int var6 = (this.height - this.backgroundHeight) / 2;
			boolean var7 = mouseX < var5 || mouseY < var6 || mouseX >= var5 + this.backgroundWidth || mouseY >= var6 + this.backgroundHeight;
			int var8 = -1;
			if (var4 != null) {
				var8 = var4.id;
			}

			if (var7) {
				var8 = -999;
			}

			if (var8 != -1) {
				boolean var9 = var8 != -999 && (Keyboard.isKeyDown(42) || Keyboard.isKeyDown(54));
				retrotweaks$click(var8, button, var9);
			}
		}
	}

	@Inject(method = "mouseReleased", at = @At("RETURN"), cancellable = true)
	private void retrotweaks$mouseReleasedOrSlotChanged(int mouseX, int mouseY, int button, CallbackInfo ci) {
		slot = this.getSlotAt(mouseX, mouseY);
		// Must come before the wheel is read (the creative item list owns its own scroll) and
		// before any drag step (a drag sweeping over picker slots must not click them).
		if (slot == null || retrotweaks$creativeOwns(slot)) return;

		/** - inventoryTransferScroll drives plain clicks so it also works on a server; the other two
		 *    edit stacks directly and stay in singleplayer. The wheel is only read when one of them
		 *    could act, so nothing else on screen loses its scroll. */
		boolean localScrollAvailable = !minecraft.world.isRemote
			&& (Config.INVENTORY.scroll.enableScrollWheelTweaks || Config.INVENTORY.scroll.priorityRoutedScroll);

		if (Config.INVENTORY.scroll.inventoryTransferScroll || localScrollAvailable) {
			/** - The wheel of THIS mouse event only. {@code Mouse.getDWheel()} is everything scrolled since
			 *    it was last read, and nothing reads it in game, so it held the hotbar scrolling done
			 *    since the last inventory screen: the first mouse move after opening the inventory
			 *    spent it on the hovered slot, and the wheel tweak pushed items into the 2x2 grid. */
			int currentWheelDegrees = Mouse.getEventDWheel();
			if ((0 != currentWheelDegrees)
					&& (isLeftClickDragStarted == false)
					&& (isRightClickDragStarted == false)
			) {
				/** - Priority-routed scroll first, then the between-inventory wheel, then cursor/slot
				 *    transfer, each only if the one before it declined. */
				boolean handled = localScrollAvailable
					&& Config.INVENTORY.scroll.priorityRoutedScroll
					&& PriorityShiftClick.handleScroll(handler, slot);

				if (!handled && Config.INVENTORY.scroll.inventoryTransferScroll) {
					handled = WheelTweak.handleScroll(handler, slot, currentWheelDegrees);
				}

				if (!handled && localScrollAvailable && Config.INVENTORY.scroll.enableScrollWheelTweaks) {
					retrotweaks$handleScrollWheel(currentWheelDegrees);
				}
			}
		}

		/** - Right-click + Drag logic = distribute one item from held items to each slot */
		if (  ( button == -1 )
		   && ( Mouse.isButtonDown(1) )
		   && ( isLeftClickDragStarted == false )
		   && ( isLeftClickDragMouseTweaksStarted == false )
		   && ( rightClickPersistentStack != null )
		) {
			ItemStack slotItemToExamine = slot.getStack();

			/** - Do nothing if slot item does not match held item or if the slot is full */
			if (  (null != slotItemToExamine)
			   && (  (!slotItemToExamine.isItemEqual(rightClickPersistentStack))
				  || (slotItemToExamine.count == rightClickPersistentStack.getMaxCount())
			      )
			) {
				return;
			}

			/** - Do nothing if there are no more items to distribute */
			ItemStack cursorStack = minecraft.player.inventory.getCursorStack();
			if (null == cursorStack) {
				return;
			}

			if (!rightClickHoveredSlots.contains(slot)) {
				retrotweaks$handleRightClickDrag(slotItemToExamine);
			} else if (Config.INVENTORY.drag.rmbDragOverFilledSlots) {
				retrotweaks$handleRightClickDragMouseTweaks();
			}
		} else {
			retrotweaks$resetRightClickDragVariables();
		}

		/** - Left-click + Drag logic = evenly distribute held items over slots */
		if (  ( button == -1 )
		   && ( Mouse.isButtonDown(0) )
		   && ( isRightClickDragStarted == false )
		) {
			if (isLeftClickDragMouseTweaksStarted) {
				retrotweaks$handleLeftClickDragMouseTweaks();
			} else if ( leftClickPersistentStack != null ) {
				if (retrotweaks$handleLeftClickDrag()) {
					return;
				}
			} else {
				retrotweaks$resetLeftClickDragVariables();
			}
		} else {
			retrotweaks$resetLeftClickDragVariables();
		}
	}

	@Unique private void retrotweaks$handleScrollWheel(int wheelDegrees) {
		ItemStack cursorStack = minecraft.player.inventory.getCursorStack();
		ItemStack slotItemToExamine = slot.getStack();

		if (  (null != cursorStack)
		   || (null != slotItemToExamine)
		   )
		{
			boolean transferAllowed = true;
			float numberOfTurns = (float)wheelDegrees / 120.0f;
			int cursorStackAmount = 0;
			int slotStackAmount = 0;
			ItemStack itemBeingTransfered = null;

			if (null != cursorStack) {
				itemBeingTransfered = cursorStack;
				cursorStackAmount = cursorStack.count;
			}

			if (null != slotItemToExamine) {
				itemBeingTransfered = slotItemToExamine;
				slotStackAmount = slotItemToExamine.count;
			}

			/** - Allow transfers if one or both of the slots are empty */
			if (  (null != cursorStack)
			   && (null != slotItemToExamine)
			) {
				/** - Prevent transfers if items in slots do not match */
				transferAllowed = cursorStack.isItemEqual(slotItemToExamine);
			}

			/** - Prevent illegal transfers that can cause bugs/dupes */
			if (  (slot.id == 0) && (handler instanceof CraftingScreenHandler)
			   || (slot.id == 2) && (handler instanceof FurnaceScreenHandler)
			   || (  (handler instanceof PlayerScreenHandler)
				  && (  (slot.id == 0)
					 ||	(slot.id == 5)
					 ||	(slot.id == 6)
					 ||	(slot.id == 7)
					 ||	(slot.id == 8)
				     )
			      )
			) {
				transferAllowed = false;
			}

			if (transferAllowed) {
				retrotweaks$scrollCursorSlotTransfer(numberOfTurns, cursorStackAmount, slotStackAmount, itemBeingTransfered);
			}
		}
	}

	@Unique private void retrotweaks$scrollCursorSlotTransfer(float numTurns, int cursorAmount, int slotAmount, ItemStack transferItem) {
		if (Config.INVENTORY.scroll.invertCursorSlotDirection) {
			numTurns *= -1;
		}

		// One item per wheel notch, towards the slot (negative) or the cursor.
		boolean toSlot = 0 > numTurns;
		int max = transferItem.getMaxCount();
		for (int turnIndex = 0; turnIndex < abs(numTurns); turnIndex++) {
			if (toSlot ? (0 == cursorAmount || slotAmount >= max) : (0 == slotAmount || cursorAmount >= max)) break;
			cursorAmount += toSlot ? -1 : 1;
			slotAmount += toSlot ? 1 : -1;
		}
		minecraft.player.inventory.setCursorStack(0 == cursorAmount ? null
			: new ItemStack(transferItem.itemId, cursorAmount, transferItem.getDamage()));
		slot.setStack(0 == slotAmount ? null
			: new ItemStack(transferItem.itemId, slotAmount, transferItem.getDamage()));
	}

	@Unique private boolean retrotweaks$handleRightClick(Slot clickedSlot) {
		ItemStack cursorStack = minecraft.player.inventory.getCursorStack();

		/** - Handle Right-click if an item is held */
		if (null != cursorStack) {

			if (null != clickedSlot) {

				/** - Record how many items are in the slot */
				if (null != clickedSlot.getStack()) {

					/** - Let vanilla minecraft handle right click with an item onto a different item */
					if ( !cursorStack.isItemEqual(clickedSlot.getStack()) ) {
						return false;
					}

					rightClickExistingAmount.add(clickedSlot.getStack().count);
				} else {
					rightClickExistingAmount.add(0);
				}

				if (cursorStack != null && rightClickPersistentStack == null && isRightClickDragStarted == false) {
					rightClickPersistentStack = cursorStack;
					rightClickItemAmount = rightClickPersistentStack.count;
					isRightClickDragStarted = true;
				}

				lastRMBSlotId = clickedSlot.id;
				lastRMBSlot = clickedSlot;
				if (Config.INVENTORY.drag.rmbPreferShiftClick) {
					boolean isShiftKeyDown = retrotweaks$shiftDown();
					retrotweaks$click(clickedSlot.id, 1, isShiftKeyDown);

					if (isShiftKeyDown) {
						retrotweaks$resetRightClickDragVariables();
					}
				} else {
					retrotweaks$click(clickedSlot.id, 1, false);
				}

				return true;
			}
		}

		return false;
	}

	@Unique private void retrotweaks$handleRightClickDragMouseTweaks() {
		if (slot.id != lastRMBSlotId) {
			ItemStack cursorStack = minecraft.player.inventory.getCursorStack();

			if (null != cursorStack ) {
				lastRMBSlotId = slot.id;
				retrotweaks$click(slot.id, 1, false);
			}
		}
	}

	@Unique private void retrotweaks$handleRightClickDrag(ItemStack slotItemToExamine) {
		/** - First slot is handled instantly in mouseClicked function */
		if (slot.id != lastRMBSlotId) {
			if (0 == rightClickHoveredSlots.size())
			{
				rightClickHoveredSlots.add(lastRMBSlot);
			}

			rightClickHoveredSlots.add(slot);

			/** - Record how many items are in the slot */
			if (null != slotItemToExamine) {
				rightClickExistingAmount.add(slotItemToExamine.count);
			}
			else
			{
				rightClickExistingAmount.add(0);
			}

			lastRMBSlotId = slot.id;
			retrotweaks$click(slot.id, 1, false);
		}
	}

	@Unique private boolean retrotweaks$cancelRightClickDrag(boolean isClientOnServer)
	{
		if (isRightClickDragStarted) {
			if (rightClickHoveredSlots.size() > 1) {
				/** - Slots cannot return to normal on a server */
				if (!isClientOnServer) {
					retrotweaks$restoreSlots(rightClickPersistentStack, rightClickItemAmount, rightClickHoveredSlots, rightClickExistingAmount);
				}

				retrotweaks$resetRightClickDragVariables();

				return true;
			}
		}

		return false;
	}

	/** Singleplayer only: puts the dragged stack back on the cursor and every crossed slot back to its pre-drag count. */
	@Unique private void retrotweaks$restoreSlots(ItemStack stack, int cursorAmount, List<Slot> slots, List<Integer> existingAmounts) {
		minecraft.player.inventory.setCursorStack(new ItemStack(stack.itemId, cursorAmount, stack.getDamage()));
		for (int index = 0; index < slots.size(); index++) {
			int existing = existingAmounts.get(index);
			slots.get(index).setStack(0 != existing ? new ItemStack(stack.itemId, existing, stack.getDamage()) : null);
		}
	}

	/** On a server slots cannot be set directly, so pick the distributed items back up with clicks (all but the newest slot). */
	@Unique private void retrotweaks$collectLeftDragOnServer() {
		for (int index = 0; index < (leftClickHoveredSlots.size() - 1); index++) {
			Slot hovered = leftClickHoveredSlots.get(index);
			ItemStack cursorStack = minecraft.player.inventory.getCursorStack();
			if (hovered.hasStack() && leftClickHoveredSlots.size() > 1) {
				if (cursorStack != null) {
					retrotweaks$click(hovered.id, 0, false);
				}
				retrotweaks$click(hovered.id, 0, false);
			}
		}
	}

	@Unique private void retrotweaks$resetRightClickDragVariables()
	{
		rightClickExistingAmount.clear();
		rightClickHoveredSlots.clear();
		rightClickPersistentStack = null;
		rightClickItemAmount = 0;
		isRightClickDragStarted = false;
	}

	@Unique private boolean retrotweaks$handleLeftClickWithItem(ItemStack cursorStack, Slot clickedSlot, boolean isClientOnServer) {
		if (null != clickedSlot) {

			/** - Record how many items are in the slot and how many items are needed to fill the slot */
			if (null != clickedSlot.getStack()) {

				if (null != cursorStack) {
					/** - Let vanilla minecraft handle left click with an item onto any item */
					if (isClientOnServer) {
						return false;
					}

					/** - Let vanilla minecraft handle left click with an item onto a different item */
					if ( !cursorStack.isItemEqual(clickedSlot.getStack()) ) {
						return false;
					}
				}

				leftClickAmountToFillPersistent.add(cursorStack.getMaxCount() - clickedSlot.getStack().count);
				leftClickExistingAmount.add(clickedSlot.getStack().count);
			} else {
				leftClickAmountToFillPersistent.add(cursorStack.getMaxCount());
				leftClickExistingAmount.add(0);
			}

			if (cursorStack != null && leftClickPersistentStack == null && isLeftClickDragStarted == false) {
				leftClickPersistentStack = cursorStack;
				leftClickItemAmount = leftClickPersistentStack.count;
				isLeftClickDragStarted = true;
			}

			lastLMBSlotId = clickedSlot.id;
			lastLMBSlot = clickedSlot;
			if (Config.INVENTORY.drag.lmbPreferShiftClick) {
				boolean isShiftKeyDown = retrotweaks$shiftDown();
				retrotweaks$click(clickedSlot.id, 0, isShiftKeyDown);

				if (isShiftKeyDown) {
					retrotweaks$resetLeftClickDragVariables();
					leftClickMouseTweaksPersistentStack = cursorStack;
					isLeftClickDragMouseTweaksStarted = true;
				}
			} else {
				retrotweaks$click(clickedSlot.id, 0, false);
			}

			return true;
		}

		return false;
	}

	/**
	 * Glass Inventory Tweaks' shift-click gate, minus the screens that route shift-clicks themselves:
	 * {@link PlayerScreenHandler} (armor routing above), {@link DispenserScreenHandler} (the router's
	 * plain clicks would bypass the server-side {@code multiplayerShiftClickDispensers} gate), and the
	 * creative screen (no OTHER container to route to; {@code CreativeScreenHandler.quickMove} owns its
	 * shift-click).
	 */
	@Unique private boolean retrotweaks$isPriorityShiftClickEligible(Slot clickedSlot) {
		return clickedSlot != null
			&& clickedSlot.hasStack()
			&& !(clickedSlot instanceof CraftingResultSlot)
			&& !(handler instanceof PlayerScreenHandler)
			&& !(handler instanceof DispenserScreenHandler)
			&& !(handler instanceof CreativeScreenHandler)
			&& retrotweaks$shiftDown();
	}

	@Unique private boolean retrotweaks$handleLeftClickWithoutItem(Slot clickedSlot) {
		/** - The MouseTweaks drag state is already armed by retrotweaks$beginLeftClickDragMouseTweaks */
		if (clickedSlot == null) return false;
		retrotweaks$click(clickedSlot.id, 0, retrotweaks$shiftDown());
		return true;
	}

	@Unique private void retrotweaks$handleLeftClickDragMouseTweaks() {
		if (slot.id != lastLMBSlotId) {
			lastLMBSlotId = slot.id;

			ItemStack slotItemToExamine = slot.getStack();
			if (null != slotItemToExamine)
			{
				if (null != leftClickMouseTweaksPersistentStack)
				{
					if (slotItemToExamine.isItemEqual(leftClickMouseTweaksPersistentStack))
					{
						if (retrotweaks$shiftDown()) {
							if (Config.INVENTORY.drag.lmbDragShiftClickHeld)
							{
								retrotweaks$dragShiftClick();
							}
						} else {
							if (Config.INVENTORY.drag.lmbDragPickUp) {
								ItemStack cursorStack = minecraft.player.inventory.getCursorStack();

								if (cursorStack == null) {
									retrotweaks$click(slot.id, 0, false);
								} else if (cursorStack.count < leftClickMouseTweaksPersistentStack.getMaxCount()) {
									int amountAbleToPickUp = leftClickMouseTweaksPersistentStack.getMaxCount() - cursorStack.count;
									int amountInSlot = slotItemToExamine.count;

									if (amountInSlot <= amountAbleToPickUp) {
										retrotweaks$click(slot.id, 0, false);
										retrotweaks$click(slot.id, 0, false);
									} else if (cursorStack.count == leftClickMouseTweaksPersistentStack.getMaxCount()) {
										slot.setStack(new ItemStack(leftClickMouseTweaksPersistentStack.itemId, cursorStack.count, leftClickMouseTweaksPersistentStack.getDamage()));
										minecraft.player.inventory.setCursorStack(new ItemStack(leftClickMouseTweaksPersistentStack.itemId, amountInSlot, leftClickMouseTweaksPersistentStack.getDamage()));
									} else {
										retrotweaks$click(slot.id, 0, false);

										slotItemToExamine = slot.getStack();
										cursorStack = minecraft.player.inventory.getCursorStack();
										amountInSlot = slotItemToExamine.count;

										slot.setStack(new ItemStack(leftClickMouseTweaksPersistentStack.itemId, cursorStack.count, leftClickMouseTweaksPersistentStack.getDamage()));
										minecraft.player.inventory.setCursorStack(new ItemStack(leftClickMouseTweaksPersistentStack.itemId, amountInSlot, leftClickMouseTweaksPersistentStack.getDamage()));
									}
								}
							}
						}
					}
				} else if (Config.INVENTORY.drag.lmbDragShiftClickAny && retrotweaks$shiftDown()) {
					retrotweaks$dragShiftClick();
				}
			}
		}
	}

	/**
	 * Shift-click the slot the drag just entered, routed like the drag's first click so a shift-drag
	 * and a plain shift-click send items to the same place.
	 */
	@Unique private void retrotweaks$dragShiftClick() {
		if (Config.INVENTORY.modern.prioritySlotShiftClick && retrotweaks$isPriorityShiftClickEligible(slot)) {
			PriorityShiftClick.shiftClick(slot, handler);
		} else {
			retrotweaks$click(slot.id, 0, true);
		}
	}

	@Unique private boolean retrotweaks$handleLeftClickDrag()
	{
		/** - Do nothing if slot has already been added to Left-click + Drag logic */
		if (!leftClickHoveredSlots.contains(slot)) {
			ItemStack slotItemToExamine = slot.getStack();

			boolean isClientOnServer = minecraft.world.isRemote;

			/** - Do nothing if slot item does not match held item */
			if (null != slotItemToExamine){

				if (isClientOnServer) {
					return true;
				}

				if (!slotItemToExamine.isItemEqual(leftClickPersistentStack)) {
					return true;
				}
			}

			/** - Do nothing if there are no more items to distribute */
			if (1.0 == (double)leftClickItemAmount / (double)leftClickHoveredSlots.size()) {
				return true;
			}

			/** - First slot is handled instantly in mouseClicked function */
			if (slot.id != lastLMBSlotId) {
				if (leftClickHoveredSlots.isEmpty())
				{
					leftClickHoveredSlots.add(lastLMBSlot);
				}

				leftClickHoveredSlots.add(slot);

				/** - Record how many items are in the slot and how many items are needed to fill the slot */
				if (null != slotItemToExamine) {
					leftClickAmountToFillPersistent.add(leftClickPersistentStack.getMaxCount() - slotItemToExamine.count);
					leftClickExistingAmount.add(slotItemToExamine.count);
				}
				else
				{
					leftClickAmountToFillPersistent.add(leftClickPersistentStack.getMaxCount());
					leftClickExistingAmount.add(0);
				}

				/** - Slots cannot return to normal on a server */
				List<Integer> leftClickAmountToFill = new ArrayList<>();
				if (!isClientOnServer) {
					minecraft.player.inventory.setCursorStack(new ItemStack(leftClickPersistentStack.itemId, leftClickItemAmount, leftClickPersistentStack.getDamage()));
					for (int leftClickHoveredSlotsIndex = 0; leftClickHoveredSlotsIndex < leftClickHoveredSlots.size(); leftClickHoveredSlotsIndex++) {
						leftClickAmountToFill.add(leftClickAmountToFillPersistent.get(leftClickHoveredSlotsIndex));
						if (0 != leftClickExistingAmount.get(leftClickHoveredSlotsIndex)) {
							leftClickHoveredSlots.get(leftClickHoveredSlotsIndex).setStack(new ItemStack(leftClickPersistentStack.itemId, leftClickExistingAmount.get(leftClickHoveredSlotsIndex), leftClickPersistentStack.getDamage()));
						} else {
							leftClickHoveredSlots.get(leftClickHoveredSlotsIndex).setStack(null);
						}
					}
				}

				/** - Prepare to distribute over slots */
				int numberOfSlotsRemainingToFill = leftClickHoveredSlots.size();
				int itemsPerSlot = leftClickItemAmount / numberOfSlotsRemainingToFill;
				int leftClickRemainingItemAmount = leftClickItemAmount;
				boolean rerunLoop;

				/** - Slots cannot return to normal on a server */
				if (!isClientOnServer) {
					/** - Distribute fewer items to slots whose max stack size will be filled */
					do {
						rerunLoop = false;
						if (0 < numberOfSlotsRemainingToFill) {
							itemsPerSlot = leftClickRemainingItemAmount / numberOfSlotsRemainingToFill;

							if (0 != itemsPerSlot) {
								for (int slotsToCheckIndex = 0; slotsToCheckIndex < leftClickAmountToFill.size(); slotsToCheckIndex++) {
									if (0 != leftClickAmountToFill.get(slotsToCheckIndex) && leftClickAmountToFill.get(slotsToCheckIndex) < itemsPerSlot) {
										/** - Just fill the slot and return */
										for (int fillTheAmountIndex = 0; fillTheAmountIndex < leftClickAmountToFill.get(slotsToCheckIndex); fillTheAmountIndex++) {
											retrotweaks$click(leftClickHoveredSlots.get(slotsToCheckIndex).id, 1, false);
										}

										leftClickRemainingItemAmount = leftClickRemainingItemAmount - leftClickAmountToFill.get(slotsToCheckIndex);
										leftClickAmountToFill.set(slotsToCheckIndex, 0);
										numberOfSlotsRemainingToFill--;
										rerunLoop = true;
									}
								}
							}
						}
					} while (rerunLoop && 0 < numberOfSlotsRemainingToFill);
				} else {
					retrotweaks$collectLeftDragOnServer();
				}

				/** - Distribute remaining items evenly over remaining slots that were not already filled to max stack size */
				List<Integer> amountToFill = isClientOnServer ? leftClickAmountToFillPersistent : leftClickAmountToFill;
				for (int distributeSlotsIndex = 0; distributeSlotsIndex < leftClickHoveredSlots.size(); distributeSlotsIndex++) {
					if (0 != amountToFill.get(distributeSlotsIndex)) {
						for (int addSlotIndex = 0; addSlotIndex < itemsPerSlot; addSlotIndex++) {
							retrotweaks$click(leftClickHoveredSlots.get(distributeSlotsIndex).id, 1, false);
						}
					}
				}
			}
		}

		return false;
	}

	@Unique private boolean retrotweaks$cancelLeftClickDrag(boolean isClientOnServer)
	{
		if (isLeftClickDragStarted) {
			if (leftClickHoveredSlots.size() > 1) {
				if (!isClientOnServer) {
					retrotweaks$restoreSlots(leftClickPersistentStack, leftClickItemAmount, leftClickHoveredSlots, leftClickExistingAmount);
				} else {
					retrotweaks$collectLeftDragOnServer();
					retrotweaks$click(leftClickHoveredSlots.get((leftClickHoveredSlots.size() - 1)).id, 0, false);
					retrotweaks$click(leftClickHoveredSlots.get((leftClickHoveredSlots.size() - 1)).id, 0, false);
				}

				retrotweaks$resetLeftClickDragVariables();
				return true;
			}
		}

		return false;
	}

	@Unique private void retrotweaks$resetLeftClickDragVariables()
	{
		leftClickExistingAmount.clear();
		leftClickAmountToFillPersistent.clear();
		leftClickHoveredSlots.clear();
		leftClickPersistentStack = null;
		leftClickMouseTweaksPersistentStack = null;
		leftClickItemAmount = 0;
		isLeftClickDragStarted = false;
		isLeftClickDragMouseTweaksStarted = false;
	}

	@Unique
	private boolean drawingHoveredSlot;

	@Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;isPointOverSlot(Lnet/minecraft/screen/slot/Slot;II)Z"))
	private boolean retrotweaks$isMouseOverSlot(HandledScreen guiContainer, Slot slot, int x, int y) {
		if (Config.INVENTORY.drag.dragGraphics) {
			return (  (drawingHoveredSlot = rightClickHoveredSlots.contains(slot))
				   || (drawingHoveredSlot = leftClickHoveredSlots.contains(slot))
				   || isPointOverSlot(slot, x, y)
				   );
		} else {
			return isPointOverSlot(slot, x, y);
		}
	}

	@Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;fillGradient(IIIIII)V", ordinal = 0), require = 0)
	private void retrotweaks$fillGradient(HandledScreen instance, int startX, int startY, int endX, int endY, int colorStart, int colorEnd) {
		if (Config.INVENTORY.drag.dragGraphics) {
			if (colorStart != colorEnd) throw new AssertionError();
			int color = drawingHoveredSlot ? 0x20ffffff : colorStart;
			this.fillGradient(startX, startY, endX, endY, color, color);
		} else {
			this.fillGradient(startX, startY, endX, endY, colorStart, colorEnd);
		}
	}

	// No drag preview stacks (unlike Glass Inventory Tweaks): this drag clicks items into the slots as
	// it goes, so the on-screen counts are already real and a preview would show double.

	@Inject(method = "keyPressed", at = @At("RETURN"))
	private void retrotweaks$keyPressed(char character, int keyCode, CallbackInfo ci) {
		// A creative slot has no stack to drop - the picker's is a template and the bin's is gone.
		if (this.slot == null || retrotweaks$creativeOwns(this.slot)) {
			return;
		}

		if (Config.INVENTORY.modern.dropKeyInInventory) {
			if (keyCode == this.minecraft.options.dropKey.code) {
				if (this.minecraft.player.inventory.getCursorStack() != null) {
					return;
				}

				retrotweaks$click(slot.id, 0, false);
				if (Config.INVENTORY.modern.ctrlDropWholeStack) {
					retrotweaks$click(-999, Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) ? 0 : 1, false);
				} else {
					retrotweaks$click(-999, 1, false);
				}
				retrotweaks$click(slot.id, 0, false);
			}
		}

		if (Config.INVENTORY.modern.numberKeyHotbarSwap) {
			if (keyCode >= Keyboard.KEY_1 && keyCode <= Keyboard.KEY_9) {
				// The hotbar slot by what it holds, not by position: mods append slots after the
				// hotbar (Simple Backpack's), so "the last nine" is not always the hotbar.
				int hotbar = retrotweaks$hotbarSlotId(keyCode - Keyboard.KEY_1);
				if (hotbar >= 0 && hotbar != slot.id) {
					if (this.minecraft.player.inventory.getCursorStack() == null) {
						retrotweaks$click(slot.id, 0, false);
					}
					retrotweaks$click(hotbar, 0, false);
					retrotweaks$click(slot.id, 0, false);
				}
			}
		}
	}

	/** The id of the screen slot showing hotbar slot {@code n} of the player's inventory, or -1. */
	@Unique
	private int retrotweaks$hotbarSlotId(int n) {
		if (this.handler.slots == null) {
			return -1;
		}
		for (Object o : this.handler.slots) {
			net.minecraft.screen.slot.Slot s = (net.minecraft.screen.slot.Slot) o;
			com.periut.retrotweaks.mixin.screen.SlotAccessor a = (com.periut.retrotweaks.mixin.screen.SlotAccessor) s;
			if (a.retrotweaks$getInventory() == this.minecraft.player.inventory && a.retrotweaks$getIndex() == n) {
				return s.id;
			}
		}
		return -1;
	}
}
