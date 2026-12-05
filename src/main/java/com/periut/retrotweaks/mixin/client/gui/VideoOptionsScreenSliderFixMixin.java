package com.periut.retrotweaks.mixin.client.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;

import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes vanilla's {@code VideoOptionsScreen.buttonClicked} rebuilding every widget on the screen
 * after every click, including the initial click that starts a slider drag. From UniTweaks
 * (bugfixes.videosettingssliderfix).
 *
 * <p>{@code Screen.mouseClicked} calls {@code isMouseOver} on the clicked widget (setting
 * {@code SliderWidget.dragging = true}), then {@code buttonClicked}, which vanilla ends with a full
 * {@code init(...)} - replacing every widget, including the one being dragged, while
 * {@code Screen.selectedButton} still points at the discarded instance. The slider jumps to the
 * click and then never tracks the drag.
 *
 * <p>Cancelling that {@code init(...)} while the mouse is down keeps the clicked widget for the
 * rest of the drag; the screen is laid out fresh when {@code buttonClicked} runs on release.
 *
 * <p>Vanilla's GUI Scale button (id 12, a four-step cycle) is excluded: it is a discrete click,
 * and skipping its relayout would leave the other buttons stale.
 */
@Environment(EnvType.CLIENT)
@Mixin(VideoOptionsScreen.class)
public class VideoOptionsScreenSliderFixMixin {

	@Inject(method = "buttonClicked",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screen/option/VideoOptionsScreen;init(Lnet/minecraft/client/Minecraft;II)V",
			shift = At.Shift.BEFORE),
		cancellable = true, require = 1)
	private void retrotweaks$cancelInit(ButtonWidget button, CallbackInfo ci) {
		if (button.id != 12 && Mouse.isButtonDown(0)) {
			ci.cancel();
		}
	}
}
