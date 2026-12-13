package com.periut.retronetwork.sync.mixin.server;

import com.periut.retronetwork.sync.RetroSync;
import com.periut.retronetwork.sync.SyncConfig;
import com.periut.retronetwork.sync.server.ClickCorrection;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Server side of click sync: per-slot correction for clients that send predictions, a reject log for the rest. */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerClickSyncMixin {

	@Shadow private ServerPlayerEntity player;

	@Inject(method = "onClickSlot", at = @At("HEAD"), cancellable = true)
	private void retronetwork$correctSlots(ClickSlotC2SPacket packet, CallbackInfo ci) {
		if (ClickCorrection.handle(this.player, packet)) ci.cancel();
	}

	/** Vanilla's reject branch: the transaction is remembered right before the whole window is resent. */
	@Inject(method = "onClickSlot", at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
	private void retronetwork$logReject(ClickSlotC2SPacket packet, CallbackInfo ci) {
		if (SyncConfig.log()) {
			ItemStack s = packet.stack;
			RetroSync.LOGGER.info("[RSYNC] click rejected " + this.player.name + " window " + packet.syncId + " slot " + packet.slot
				+ (packet.holdingShift ? " shift" : "") + " button " + packet.button + " client said " + (s == null ? "empty" : s.itemId + "x" + s.count + ":" + s.getDamage()));
		}
	}
}
