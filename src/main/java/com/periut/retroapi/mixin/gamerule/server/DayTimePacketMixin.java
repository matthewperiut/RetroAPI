package com.periut.retroapi.mixin.gamerule.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.gamerule.HeldSun;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerLoginNetworkHandler;
import net.minecraft.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A client only uses the time it is sent to draw the sky, so it is sent the sky's time ({@link HeldSun}). */
@Mixin({MinecraftServer.class, PlayerManager.class, ServerLoginNetworkHandler.class})
public class DayTimePacketMixin {
	@WrapOperation(
		method = {"tick", "sendWorldInfo", "accept"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/ServerWorld;getTime()J")
	)
	private long retroapi$sendDayTime(ServerWorld world, Operation<Long> original) {
		return original.call(world) - ((HeldSun) world.getProperties()).retroapi$heldSun();
	}
}
