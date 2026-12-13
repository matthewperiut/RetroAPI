package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.gamemode.FlightPrediction;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After the local player's movement: tells the server about a flight change it has not heard of, which is
 * touching down (decided by this tick's physics) or being grounded by a mode change. Sent before this
 * tick's movement packet, so the server applies it at the same point in the player's path.
 */
@Mixin(ClientPlayerEntity.class)
public class FlightReportMixin {
	@Inject(method = "tickMovement", at = @At("TAIL"))
	private void retroapi$reportFlight(CallbackInfo ci) {
		ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;
		if (player.world != null && player.world.isRemote) {
			FlightPrediction.afterTick(player);
		}
	}
}
