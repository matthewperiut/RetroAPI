package com.periut.retronetwork.warm.mixin.client;

import net.minecraft.client.gui.screen.Screen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The warm bench types into a screen as the keyboard would. */
@Mixin(Screen.class)
public interface ScreenKeyInvoker {
	@Invoker("keyPressed")
	void retronetwork$keyPressed(char character, int keyCode);
}
