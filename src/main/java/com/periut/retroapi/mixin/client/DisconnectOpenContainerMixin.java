package com.periut.retroapi.mixin.client;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Losing the connection clears the client's player before the open screen is closed, and beta's crafting table (like
 * some mod screens) closes its handler with that player: a crash instead of the "connection lost" screen.
 */
@Mixin(ScreenHandler.class)
public class DisconnectOpenContainerMixin {

	@Inject(method = "onClosed", at = @At("HEAD"), cancellable = true)
	private void retroapi$noPlayerLeft(PlayerEntity player, CallbackInfo ci) {
		if (player == null) {
			ci.cancel();
		}
	}
}
