package com.periut.retroapi.mixin.client;

import com.periut.retroapi.client.HeldButtons;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** See {@link HeldButtonScreenOpenMixin}: drops press/release events of buttons held when the screen opened, until released once. */
@Mixin(Screen.class)
public abstract class ScreenHeldButtonMixin {
	@Inject(method = "onMouseEvent", at = @At("HEAD"), cancellable = true)
	private void retroapi$swallowHeld(CallbackInfo ci) {
		if (HeldButtons.mask == 0 || HeldButtons.screen != (Object) this) return;
		int b = Mouse.getEventButton();
		if (b < 0 || b > 2 || (HeldButtons.mask & (1 << b)) == 0) return;
		if (!Mouse.getEventButtonState()) HeldButtons.mask &= ~(1 << b);
		if (HeldButtons.mask == 0) HeldButtons.screen = null;
		ci.cancel();
	}
}
