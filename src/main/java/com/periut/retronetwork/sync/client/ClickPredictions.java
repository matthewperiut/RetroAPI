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
 */
public final class ClickPredictions {

	private ClickPredictions() {}

	private static ScreenHandler handler;
	private static final List<ItemStack> before = new ArrayList<>();
	private static ItemStack cursorBefore;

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
	}
}
