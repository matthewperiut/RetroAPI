package com.periut.retronetwork.playerlist.mixin.client;

import com.periut.retronetwork.playerlist.client.PlayerListClient;
import com.periut.retronetwork.playerlist.client.PlayerListRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.ScreenScaler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the Tab player list over the HUD while the key is held. */
@Mixin(InGameHud.class)
public abstract class PlayerListHudMixin {

	@Shadow private Minecraft minecraft;

	@Inject(method = "render", at = @At("TAIL"))
	private void retronetwork$playerList(float tickDelta, boolean screenOpen, int mouseX, int mouseY, CallbackInfo ci) {
		PlayerListClient.Snapshot s = PlayerListClient.visible(this.minecraft);
		if (s == null) return;
		int width = new ScreenScaler(this.minecraft.options, this.minecraft.displayWidth, this.minecraft.displayHeight).getScaledWidth();
		PlayerListRenderer.render(this.minecraft, s, width);
	}
}
