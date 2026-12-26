package com.periut.retronetwork.sync.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.periut.retronetwork.sync.SyncConfig;
import com.periut.retronetwork.sync.client.ClickPredictions;
import com.periut.retronetwork.sync.debug.SyncBench;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.play.ChatMessagePacket;
import net.minecraft.network.packet.play.PlayerMovePacket;
import net.minecraft.network.packet.play.ScreenHandlerAcknowledgementPacket;
import net.minecraft.network.packet.s2c.play.InventoryS2CPacket;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Client side of movement and click sync: what the server corrected. */
@Mixin(ClientNetworkHandler.class)
public abstract class ClientNetworkHandlerSyncMixin {

	@Shadow private Minecraft minecraft;

	@Inject(method = "onPlayerMove", at = @At("HEAD"))
	private void retronetwork$countReset(PlayerMovePacket packet, CallbackInfo ci) {
		// A server position packet carries the feet height in eyeHeight (y is feet + 1.62).
		if (SyncBench.ACTIVE && packet.changePosition) SyncBench.onServerPosition(this.minecraft, packet.x, packet.eyeHeight, packet.z);
	}

	/**
	 * A server position names the feet: beta servers send {@code y = feet + 1.62} (and the feet in eyeHeight),
	 * and vanilla applies {@code y} as the eye, which is only right for a standing player. Swimming or
	 * crawling (eye height 0.4) put the player 1.22 blocks too high, the echo the server waits for then
	 * misses its 0.1 tolerance, and the server ignores every move from then on (the player is frozen
	 * server-side while walking on locally). Apply it at the feet with the player's own eye height instead.
	 * Only when the packet has the standard 1.62 spacing, so any other server keeps vanilla behaviour.
	 */
	@WrapOperation(method = "onPlayerMove", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/entity/player/PlayerEntity;setPositionAndAngles(DDDFF)V"))
	private void retronetwork$feetAnchored(PlayerEntity player, double x, double y, double z, float yaw, float pitch,
			Operation<Void> original, @Local(argsOnly = true) PlayerMovePacket packet) {
		if (SyncConfig.on(SyncConfig.CLIENT.feetTeleports) && packet.changePosition
				&& Math.abs(packet.y - packet.eyeHeight - 1.62F) < 1.0E-3 && player.standingEyeHeight != 1.62F) {
			y = packet.eyeHeight + player.standingEyeHeight;
		}
		original.call(player, x, y, z, yaw, pitch);
	}

	@Inject(method = "onChatMessage", at = @At("HEAD"))
	private void retronetwork$benchChat(ChatMessagePacket packet, CallbackInfo ci) {
		if (SyncBench.ACTIVE) SyncBench.onChat(packet.chatMessage);
	}

	@Inject(method = "onScreenHandlerAcknowledgement", at = @At("HEAD"))
	private void retronetwork$clickAnswered(ScreenHandlerAcknowledgementPacket packet, CallbackInfo ci) {
		ClickPredictions.answered(packet.syncId, packet.actionType);
		if (SyncBench.ACTIVE) SyncBench.onAck(packet.syncId, packet.actionType, packet.accepted);
	}

	@Inject(method = "onInventory", at = @At("HEAD"))
	private void retronetwork$windowSent(InventoryS2CPacket packet, CallbackInfo ci) {
		ClickPredictions.windowSent();
		if (SyncBench.ACTIVE) SyncBench.onWindowContents(packet.syncId);
	}

	@Inject(method = "onScreenHandlerSlotUpdate", at = @At("HEAD"), cancellable = true)
	private void retronetwork$skipOutdatedSlot(ScreenHandlerSlotUpdateS2CPacket packet, CallbackInfo ci) {
		if (SyncBench.ACTIVE) SyncBench.onSlotFix(packet.syncId, packet.slot);
		if (ClickPredictions.outdated(this.minecraft.player.currentScreenHandler.syncId, packet.syncId, packet.slot)) ci.cancel();
	}
}
