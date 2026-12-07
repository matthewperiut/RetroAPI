package com.periut.retroapi.gui;

/**
 * Opt-in for inventory sorting mods (the Inventory Tweaks port reads this): a {@code ScreenHandler}
 * that implements it says which of its slots form a sortable grid, so the sort buttons ("s", "v", "h")
 * and middle-click sorting work on it like on a vanilla chest. Nothing here depends on a sorting mod.
 *
 * <pre>{@code
 * public class MyChestHandler extends ScreenHandler implements RetroSortableContainer {
 *     public int getSortableSlotStart() { return 0; }
 *     public int getSortableSlotEnd() { return 54; }
 *     public int getSortableRowLength() { return 9; }
 * }
 * }</pre>
 *
 * <p>The handler's last 36 slots must be the player inventory (27 main, then 9 hotbar), as on vanilla
 * containers. The sort buttons are drawn at the top right of the screen's background, inside the
 * title strip, so the background needs about 16 free pixels above its first slot row there.
 */
public interface RetroSortableContainer {
	/** Index into the handler's slot list of the first sortable slot. */
	int getSortableSlotStart();

	/** Index into the handler's slot list just past the last sortable slot. */
	int getSortableSlotEnd();

	/**
	 * Slots per row of the sortable grid. Return 0 or less when this particular handler instance is
	 * not sortable (for a handler class shared by several machines).
	 */
	int getSortableRowLength();
}
