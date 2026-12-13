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

@Mixin(Screen.class)
public class ScreenInputPredictMixin {
	@Inject(method = "onMouseEvent", at = @At("HEAD"), cancellable = true)
	private void retronetwork$holdClicks(CallbackInfo ci) {
		if (ScreenPredictions.blocksInput((Screen) (Object) this)) ci.cancel();
	}

	@Inject(method = "onKeyboardEvent", at = @At("HEAD"), cancellable = true)
	private void retronetwork$holdKeys(CallbackInfo ci) {
		if (ScreenPredictions.blocksInput((Screen) (Object) this)) ci.cancel();
	}
}
