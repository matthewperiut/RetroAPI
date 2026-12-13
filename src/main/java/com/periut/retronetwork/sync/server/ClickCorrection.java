package com.periut.retronetwork.sync.server;

import com.periut.retroapi.entrypoint.RetroServerModInitializer;
import com.periut.retronetwork.sync.ClickWire;
import com.periut.retronetwork.sync.RetroSync;
import com.periut.retronetwork.sync.SyncChannels;
import com.periut.retronetwork.sync.SyncConfig;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.play.ScreenHandlerAcknowledgementPacket;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Server half of the per-slot click correction. Vanilla answers a click whose result it disagrees with by
 * rejecting it, resending the whole window and ignoring the player's clicks until the client acknowledges
 * (so the clicks already on their way are dropped and reverted too); and it answers an agreeing click by
 * assuming every other slot came out the same on the client, which is how a shift-click that landed
 * elsewhere leaves the two sides apart until the next reject.
 *
 * <p>For a click that comes with the client's prediction (see {@code ClickPredictions}), the server instead
 * runs the click, accepts it, and sends a slot update for every slot (and the cursor) where its result
 * differs from what the client now shows: the client's predicted slots, and the server's last sent state for
 * the rest. The player is never paused. A click without a prediction takes the vanilla path.
 */
public final class ClickCorrection implements RetroServerModInitializer {

	private static final class Prediction {
		int syncId;
		short action;
		final Map<Integer, ItemStack> slots = new HashMap<>();
		ItemStack cursor;
	}

	private static final Map<ServerPlayerEntity, Prediction> PENDING = new WeakHashMap<>();

	public static int clicks, mismatches, slotFixes;

	@Override
	public void initRetroServer() {
		ServerPlayNetworking.registerListener(SyncChannels.CLICK, (context, buffer) -> {
			Prediction p = new Prediction();
			p.syncId = buffer.readByte();
			p.action = buffer.readShort();
			int n = buffer.readShort();
			for (int i = 0; i < n; i++) {
				int slot = buffer.readShort();
				p.slots.put(slot, ClickWire.read(buffer));
			}
			p.cursor = ClickWire.read(buffer);
			context.ensureOnMainThread();
			PENDING.put(context.player(), p);
		});
	}

	/** From onClickSlot's head; true when the click was handled here. */
	public static boolean handle(ServerPlayerEntity player, ClickSlotC2SPacket packet) {
		Prediction p = PENDING.remove(player);
		if (p == null || !SyncConfig.on(SyncConfig.SERVER.clickCorrection)
				|| p.syncId != packet.syncId || p.action != packet.actionType) {
			return false;
		}
		ScreenHandler handler = player.currentScreenHandler;
		if (handler.syncId != packet.syncId || !handler.canOpen(player)) return false;

		ItemStack result = handler.onSlotClick(packet.slot, packet.button, packet.holdingShift, player);
		boolean agreed = ItemStack.areEqual(packet.stack, result);
		player.networkHandler.sendPacket(new ScreenHandlerAcknowledgementPacket(packet.syncId, packet.actionType, true));

		int fixed = 0;
		StringBuilder which = SyncConfig.log() ? new StringBuilder() : null;
		for (int i = 0; i < handler.slots.size(); i++) {
			ItemStack server = ((Slot) handler.slots.get(i)).getStack();
			ItemStack client = p.slots.containsKey(i) ? p.slots.get(i) : handler.trackedStacks.get(i);
			if (!ItemStack.areEqual(server, client)) {
				player.networkHandler.sendPacket(new ScreenHandlerSlotUpdateS2CPacket(handler.syncId, i, server));
				fixed++;
				if (which != null) which.append(' ').append(i);
			}
			handler.trackedStacks.set(i, server == null ? null : server.copy());
		}
		ItemStack cursor = player.inventory.getCursorStack();
		if (!ItemStack.areEqual(cursor, p.cursor)) {
			player.networkHandler.sendPacket(new ScreenHandlerSlotUpdateS2CPacket(-1, -1, cursor));
			fixed++;
			if (which != null) which.append(" cursor");
		}

		clicks++;
		if (!agreed) mismatches++;
		slotFixes += fixed;
		if (which != null && (fixed > 0 || !agreed)) {
			RetroSync.LOGGER.info("[RSYNC] click " + player.name + " window " + packet.syncId + " slot " + packet.slot
				+ (packet.holdingShift ? " shift" : "") + " button " + packet.button + (agreed ? "" : " (vanilla would reject)")
				+ " fixed:" + (fixed == 0 ? " none" : which));
		}
		return true;
	}
}
