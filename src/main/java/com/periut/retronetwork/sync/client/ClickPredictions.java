package com.periut.retronetwork.sync.client;

import com.periut.retronetwork.sync.ClickWire;
import com.periut.retronetwork.sync.SyncChannels;
import com.periut.retronetwork.sync.SyncConfig;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

import net.ornithemc.osl.networking.api.client.ClientPlayNetworking;

import java.util.ArrayList;
import java.util.List;

/**
 * Tells a RetroNetwork server what this client's slots look like after each click it simulated, so the
 * server can correct exactly the slots it disagrees with (modern's {@code ServerboundContainerClickPacket}
 * changed-slots map). Against any other server nothing is sent and vanilla's transaction check applies.
 *
 * <p>Until the server answers a click, its updates for the slots the click changed and for the cursor are from
 * before it saw the click. They are not shown: the server compares its result with the click's, not with them,
 * so a match would leave them standing as ghost stacks. A mismatch is sent after the answer.
 */
public final class ClickPredictions {

	private ClickPredictions() {}

	private static ScreenHandler handler;
	private static final List<ItemStack> before = new ArrayList<>();
	private static ItemStack cursorBefore;

	/** A click the server has not answered yet, and the slots it changed here. */
	private record Click(short action, List<Integer> slots) {}

	/** All in the window {@link #clickedWindow}. */
	private static final List<Click> UNANSWERED = new ArrayList<>();
	private static int clickedWindow;

	static void clicked(int syncId, short action, List<Integer> slots) {
		if (syncId != clickedWindow) UNANSWERED.clear();
		clickedWindow = syncId;
		UNANSWERED.add(new Click(action, slots));
	}

	/** The server answered this click, and so every one before it. */
	public static void answered(int syncId, short action) {
		if (syncId == clickedWindow) UNANSWERED.removeIf(c -> (short) (c.action - action) <= 0);
	}

	/** The server sent a whole window: it opened one, or refused a click and ignores those on their way. */
	public static void windowSent() {
		UNANSWERED.clear();
	}

	/** Whether a slot update (window -1: the cursor) is older than a click made since in the open window. */
	public static boolean outdated(int openWindow, int syncId, int slot) {
		if (UNANSWERED.isEmpty() || openWindow != clickedWindow) return false;
		if (syncId == -1) return true;
		if (syncId != clickedWindow) return false;
		for (Click c : UNANSWERED) {
			if (c.slots.contains(slot)) return true;
		}
		return false;
	}

	private static boolean active() {
		return SyncConfig.on(SyncConfig.CLIENT.clickPredictions) && ClientPlayNetworking.isPlayReady(SyncChannels.CLICK);
	}

	/** Before the click is simulated. */
	public static void snapshot(PlayerEntity player) {
		handler = null;
		if (player == null || player.currentScreenHandler == null || !active()) return;
		handler = player.currentScreenHandler;
		before.clear();
		for (Object o : handler.slots) {
			ItemStack s = ((Slot) o).getStack();
			before.add(s == null ? null : s.copy());
		}
		ItemStack c = player.inventory.getCursorStack();
		cursorBefore = c == null ? null : c.copy();
	}

	/** After the click was simulated, just before its packet is sent. */
	public static void send(PlayerEntity player, ClickSlotC2SPacket click) {
		ScreenHandler h = handler;
		handler = null;
		if (h == null || player == null || h != player.currentScreenHandler || h.syncId != click.syncId) return;
		List<Integer> changed = new ArrayList<>();
		int n = Math.min(h.slots.size(), before.size());
		for (int i = 0; i < n; i++) {
			if (!ItemStack.areEqual(before.get(i), ((Slot) h.slots.get(i)).getStack())) changed.add(i);
		}
		final ItemStack cursor = player.inventory.getCursorStack();
		final int syncId = click.syncId;
		final short action = click.actionType;
		ClientPlayNetworking.send(SyncChannels.CLICK, buffer -> {
			buffer.writeByte(syncId);
			buffer.writeShort(action);
			buffer.writeShort(changed.size());
			for (int i : changed) {
				buffer.writeShort(i);
				ClickWire.write(buffer, ((Slot) h.slots.get(i)).getStack());
			}
			ClickWire.write(buffer, cursor);
		});
		clicked(syncId, action, changed);
	}
}
