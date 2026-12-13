package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.ScreenPredictions;

import net.minecraft.block.ChestBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftSetScreenPredictMixin {
	/** Skips only the server's re-open of the screen that is already up. */
	@Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
	private void retronetwork$adoptPredictedScreen(Screen screen, CallbackInfo ci) {
		if (ScreenPredictions.onSetScreen((Minecraft) (Object) this, screen)) ci.cancel();
	}
}
