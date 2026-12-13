package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.gamemode.FlightPrediction;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leaving a world ends the flight conversation with its server; the next one starts from scratch. */
@Mixin(Minecraft.class)
public class FlightSessionMixin {
	@Inject(method = "setWorld(Lnet/minecraft/world/World;Ljava/lang/String;Lnet/minecraft/entity/player/PlayerEntity;)V", at = @At("TAIL"))
	private void retroapi$resetFlight(World world, String message, PlayerEntity player, CallbackInfo ci) {
		if (world == null) {
			FlightPrediction.reset();
		}
	}
}
