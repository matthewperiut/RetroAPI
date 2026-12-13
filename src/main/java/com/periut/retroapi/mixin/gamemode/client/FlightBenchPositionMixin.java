package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.gamemode.debug.FlightBench;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.network.packet.play.PlayerMovePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link FlightBench}: counts the server's position corrections. Inert unless the bench is on. */
@Mixin(ClientNetworkHandler.class)
public class FlightBenchPositionMixin {
	@Shadow private Minecraft minecraft;

	@Inject(method = "onPlayerMove", at = @At("HEAD"))
	private void retroapi$flightBenchPosition(PlayerMovePacket packet, CallbackInfo ci) {
		// A server position packet carries the feet height in eyeHeight.
		if (FlightBench.ACTIVE && packet.changePosition) {
			FlightBench.onServerPosition(this.minecraft, packet.x, packet.eyeHeight, packet.z);
		}
	}
}
