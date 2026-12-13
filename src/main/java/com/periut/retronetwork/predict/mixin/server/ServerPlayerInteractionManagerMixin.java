package com.periut.retronetwork.predict.mixin.server;

import com.periut.retronetwork.predict.server.PredictServer;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.network.ServerPlayerInteractionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Remembers which positions a player really broke, so a BREAK ack can say so even if the hole refilled. */
@Mixin(ServerPlayerInteractionManager.class)
public class ServerPlayerInteractionManagerMixin {

	@Shadow public PlayerEntity player;

	@Inject(method = "tryBreakBlock", at = @At("RETURN"))
	private void retronetwork$recordBreak(int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && this.player instanceof ServerPlayerEntity serverPlayer) {
			PredictServer.onBroken(serverPlayer, x, y, z);
		}
	}
}
