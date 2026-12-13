package com.periut.retroapi.mixin.client;

import com.periut.retroapi.client.HeldButtons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A screen opened from the world while a mouse button is held (a right-click on a chest, a backpack in hand)
 * must not receive that press, nor its release, as clicks: the press is still queued (multiplayer per-frame
 * input, prediction) or its release arrives next. Records the held buttons; {@link ScreenHeldButtonMixin}
 * swallows the matching press/release events.
 */
@Mixin(Minecraft.class)
public abstract class HeldButtonScreenOpenMixin {
	@Shadow public Screen currentScreen;

	@Inject(method = "setScreen", at = @At("HEAD"))
	private void retroapi$heldHead(Screen screen, CallbackInfo ci) {
		HeldButtons.fromWorld = this.currentScreen == null;
	}

	@Inject(method = "setScreen", at = @At("TAIL"))
	private void retroapi$heldTail(Screen screen, CallbackInfo ci) {
		int mask = 0;
		if (screen != null && HeldButtons.fromWorld && screen == this.currentScreen && Mouse.isCreated()) {
			for (int b = 0; b < 3; b++) if (Mouse.isButtonDown(b)) mask |= 1 << b;
		}
		HeldButtons.screen = mask == 0 ? null : screen;
		HeldButtons.mask = mask;
	}
}
