package com.periut.retronetwork.sync.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retronetwork.sync.client.ClickPredictions;
import com.periut.retronetwork.sync.debug.SyncBench;

import net.minecraft.client.MultiplayerInteractionManager;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.sugar.Local;

/** Client side of click sync: the changed slots go out just ahead of the click (see {@link ClickPredictions}). */
@Mixin(MultiplayerInteractionManager.class)
public abstract class MultiplayerInteractionManagerSyncMixin {

	@Inject(method = "clickSlot", at = @At("HEAD"))
	private void retronetwork$snapshot(int syncId, int slotId, int button, boolean shift, PlayerEntity player, CallbackInfoReturnable<ItemStack> cir) {
		ClickPredictions.snapshot(player);
	}

	@WrapOperation(method = "clickSlot", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/network/ClientNetworkHandler;sendPacket(Lnet/minecraft/network/packet/Packet;)V"))
	private void retronetwork$sendClick(ClientNetworkHandler handler, Packet packet, Operation<Void> original,
			@Local(argsOnly = true) PlayerEntity player) {
		if (packet instanceof ClickSlotC2SPacket click) {
			if (SyncBench.ACTIVE) SyncBench.onClick(click.actionType, click.syncId, click.slot, click.button, click.holdingShift);
			ClickPredictions.send(player, click);
		}
		original.call(handler, packet);
	}
}
