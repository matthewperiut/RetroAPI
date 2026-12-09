package com.periut.retroapi.mixin.client;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla {@code HandledScreen.render} draws slots, the cursor stack and the slot tooltip, then calls
 * {@code super.render}, which draws the buttons last: any button a mod adds to a container screen (Inventory
 * Tweaks' sort buttons, machine GUI buttons) covers the tooltip and the held stack. Beta containers had no
 * buttons, so it never showed. Draw the buttons right after the background instead, and give the late
 * {@code super.render} an empty list for that one call.
 */
@Mixin(HandledScreen.class)
public abstract class HandledScreenButtonOrderMixin extends Screen {
	@Unique
	private List<ButtonWidget> retroapi$buttons;

	@Inject(method = "render(IIF)V", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
		target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;drawBackground(F)V"))
	private void retroapi$drawButtonsEarly(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		// Another hook at this point (NEI's panel) may leave item lighting on, which shades the buttons.
		// Vanilla turns its own lighting on right after this, so nothing needs restoring.
		GL11.glDisable(GL11.GL_LIGHTING);
		for (int i = 0; i < this.buttons.size(); i++) {
			GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			this.buttons.get(i).render(this.minecraft, mouseX, mouseY);
		}
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

	@Inject(method = "render(IIF)V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/screen/Screen;render(IIF)V"))
	private void retroapi$hideButtonsFromLateDraw(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		this.retroapi$buttons = this.buttons;
		this.buttons = Collections.emptyList();
	}

	@Inject(method = "render(IIF)V", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
		target = "Lnet/minecraft/client/gui/screen/Screen;render(IIF)V"))
	private void retroapi$restoreButtons(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (this.retroapi$buttons != null) {
			this.buttons = this.retroapi$buttons;
			this.retroapi$buttons = null;
		}
	}
}
