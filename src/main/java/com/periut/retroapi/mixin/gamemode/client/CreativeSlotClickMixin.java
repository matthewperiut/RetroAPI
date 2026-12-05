package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.gamemode.screen.CreativeScreenHandler;
import net.minecraft.client.MultiplayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The creative screen's clicks never become window-click packets.
 *
 * <p>The server only knows the player's own 45-slot {@code PlayerScreenHandler}, while RetroAPI's
 * creative menu is a client-side container with more. Vanilla's multiplayer manager would post every
 * click with its slot id, and an id past 44 throws {@code IndexOutOfBoundsException} out of the
 * server's {@code quickMove}, dropping the packet and desyncing the inventory.
 *
 * <p>As in modern, the creative screen never sends a container click; changed slots are reported
 * through {@code CreativeSync} instead. So the click is applied locally and the send is cancelled.
 */
@Mixin(MultiplayerInteractionManager.class)
public class CreativeSlotClickMixin {

	@Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
	private void retroapi$keepCreativeClicksLocal(int syncId, int slotId, int button, boolean shift,
			PlayerEntity player, CallbackInfoReturnable<ItemStack> cir) {
		if (player != null && player.currentScreenHandler instanceof CreativeScreenHandler handler) {
			cir.setReturnValue(handler.onSlotClick(slotId, button, shift, player));
		}
	}
}
