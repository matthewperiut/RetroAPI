package com.periut.retroapi.mixin.client;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.SignEditScreen;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Losing the connection clears the client's world before the open screen is closed, and beta's sign screen asks that
 * world whether to send its text: a crash instead of the "connection lost" screen.
 */
@Mixin(SignEditScreen.class)
public class DisconnectOpenSignMixin extends Screen {

	@Inject(method = "removed", at = @At("HEAD"), cancellable = true)
	private void retroapi$noWorldLeft(CallbackInfo ci) {
		if (this.minecraft.world == null) {
			Keyboard.enableRepeatEvents(false);
			ci.cancel();
		}
	}
}
