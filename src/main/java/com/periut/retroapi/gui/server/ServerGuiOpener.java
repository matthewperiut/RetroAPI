package com.periut.retroapi.gui.server;

import com.periut.retroapi.gui.GuiOpener;
import com.periut.retroapi.mixin.gui.ServerPlayerEntitySyncIdAccessor;
import com.periut.retroapi.netsync.BlockEntityAutoSync;
import com.periut.retroapi.network.RetroAPINetworking;
import com.periut.retroapi.register.blockentity.BlockEntitySyncServer;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerListener;
import net.ornithemc.osl.core.api.util.NamespacedIdentifier;
import net.ornithemc.osl.networking.api.server.ServerPlayNetworking;

/**
 * Dedicated-server GUI opener: assigns a window sync id, tells the client which registered
 * screen to open via the {@code retroapi:open_gui} channel, and installs the container on the
 * player so vanilla window-item sync packets flow. Mirrors StationAPI's {@code GuiHelperServerImpl}.
 */
public class ServerGuiOpener implements GuiOpener {

	@Override
	public void open(PlayerEntity player, NamespacedIdentifier id, Inventory inventory, ScreenHandler container) {
		// Fake players (machines acting as a player) have no connection to open a screen on.
		if (!(player instanceof ServerPlayerEntity serverPlayer)) {
			return;
		}
		ServerPlayerEntitySyncIdAccessor accessor = (ServerPlayerEntitySyncIdAccessor) serverPlayer;
		accessor.retroapi$incrementScreenHandlerSyncId();
		int syncId = accessor.retroapi$getScreenHandlerSyncId();

		BlockEntity blockEntity = inventory instanceof BlockEntity be && be.world == player.world ? be : null;
		// The screen may read the block entity's own state: have it there, fresh.
		if (blockEntity != null && BlockEntityAutoSync.isSynced(blockEntity)) {
			BlockEntitySyncServer.sendTo(serverPlayer, blockEntity);
		}
		ServerPlayNetworking.send(serverPlayer, RetroAPINetworking.OPEN_GUI_CHANNEL, buffer -> {
			buffer.writeString(id.toString());
			buffer.writeVarInt(syncId);
			// What the container belongs to, for screens registered with registerForTarget. Older clients stop above.
			if (blockEntity != null) {
				buffer.writeByte(1);
				buffer.writeInt(blockEntity.x);
				buffer.writeInt(blockEntity.y);
				buffer.writeInt(blockEntity.z);
			} else if (inventory instanceof Entity entity) {
				buffer.writeByte(2);
				buffer.writeInt(entity.id);
			}
		});

		// The client swaps screens without a close packet (a second click before the first screen arrived, a button
		// that opens another screen), so nothing else would tell the old one: it may count its viewers.
		if (player.currentScreenHandler != player.playerScreenHandler) {
			player.currentScreenHandler.onClosed(player);
		}
		player.currentScreenHandler = container;
		container.syncId = syncId;
		container.addListener((ScreenHandlerListener) serverPlayer);
	}
}
