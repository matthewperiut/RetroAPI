package com.periut.retronetwork.warm.mixin.client;

import com.periut.retronetwork.warm.client.WarmOpen;

import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.screen.FurnaceScreenHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server's cook time does not pull a locally simulated furnace back by a tick or two of latency. */
@Mixin(FurnaceScreenHandler.class)
public class FurnaceScreenHandlerWarmMixin {
	@Shadow private FurnaceBlockEntity furnaceBlockEntity;

	@Inject(method = "setProperty", at = @At("HEAD"), cancellable = true)
	private void retronetwork$keepLocalCookTime(int id, int value, CallbackInfo ci) {
		if (id == 0 && WarmOpen.keepLocalCook(this.furnaceBlockEntity.cookTime, value)) ci.cancel();
	}
}
