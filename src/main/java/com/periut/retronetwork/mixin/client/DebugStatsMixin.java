package com.periut.retronetwork.mixin.client;

import com.periut.retronetwork.stats.client.StatsClient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.util.ScreenScaler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * "Show Network Stats": ping and server tick time under the memory lines on the F3 screen. Ping is the network
 * round trip (answered off the main threads); server response is how long this player's packets wait for the
 * server's main thread, averaged since the previous ping.
 */
@Mixin(InGameHud.class)
public abstract class DebugStatsMixin {

	@Shadow private Minecraft minecraft;

	@Inject(method = "render", at = @At(value = "INVOKE", ordinal = 5, shift = At.Shift.AFTER,
		target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V"))
	private void retronetwork$netStats(float tickDelta, boolean screenOpen, int mouseX, int mouseY, CallbackInfo ci) {
		if (!StatsClient.poll()) return;
		TextRenderer font = this.minecraft.textRenderer;
		int width = new ScreenScaler(this.minecraft.options, this.minecraft.displayWidth, this.minecraft.displayHeight).getScaledWidth();
		float ping = StatsClient.ping();
		String line = "Ping: " + (ping < 10F ? String.format("%.1f", ping) : String.valueOf(Math.round(ping))) + " ms";
		float response = StatsClient.responseAvg();
		if (response >= 0F) line += String.format(", server response %.1f ms (max %.0f)", response, StatsClient.responseMax());
		font.drawWithShadow(line, width - font.getWidth(line) - 2, 42, ping < 100 ? 0x55FF55 : ping < 250 ? 0xFFFF55 : 0xFF5555);
		float avg = StatsClient.avgMspt();
		line = String.format("Server: %.1f ms/tick (max %.1f), %.1f TPS", avg, StatsClient.maxMspt(), StatsClient.tps());
		font.drawWithShadow(line, width - font.getWidth(line) - 2, 52, avg < 40 ? 0x55FF55 : avg < 50 ? 0xFFFF55 : 0xFF5555);
	}
}
