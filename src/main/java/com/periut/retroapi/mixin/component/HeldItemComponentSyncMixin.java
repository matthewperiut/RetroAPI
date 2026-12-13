package com.periut.retroapi.mixin.component;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.component.ComponentSync;

import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayNetworkHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Using an item syncs the slot silently ({@code skipPacketSlotUpdates}) and then resends the held
 * stack only if it differs from the client's (id/count/damage, the packet carries no components).
 * A use that changed only the held stack's components was therefore never sent. Snapshot the held
 * stack before the use and resend when its components changed.
 */
@Mixin(ServerPlayNetworkHandler.class)
public class HeldItemComponentSyncMixin {

	@Shadow
	private ServerPlayerEntity player;

	@Unique
	private ItemStack retroapi$heldBefore;

	@Inject(method = "onPlayerInteractBlock", at = @At("HEAD"))
	private void retroapi$snapshotHeld(PlayerInteractBlockC2SPacket packet, CallbackInfo ci) {
		this.retroapi$heldBefore = ItemStack.clone(this.player.inventory.getSelectedItem());
	}

	@WrapOperation(
		method = "onPlayerInteractBlock",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/item/ItemStack;areEqual(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z"))
	private boolean retroapi$resendOnComponentChange(ItemStack held, ItemStack clientStack, Operation<Boolean> original) {
		ItemStack before = this.retroapi$heldBefore;
		this.retroapi$heldBefore = null;
		return original.call(held, clientStack)
			&& (before == null || held == null || ComponentSync.sameComponents(before, held));
	}
}
