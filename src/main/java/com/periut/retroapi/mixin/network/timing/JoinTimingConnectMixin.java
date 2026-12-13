package com.periut.retroapi.mixin.network.timing;

import com.periut.retroapi.network.JoinTiming;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.ConnectScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Start of the client's {@link JoinTiming} timeline. */
@Mixin(ConnectScreen.class)
public class JoinTimingConnectMixin {
	@Inject(method = "<init>(Lnet/minecraft/client/Minecraft;Ljava/lang/String;I)V", at = @At("TAIL"))
	private void retroapi$start(Minecraft minecraft, String address, int port, CallbackInfo ci) {
		JoinTiming.start("client");
	}
}
