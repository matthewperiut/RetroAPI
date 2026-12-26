package com.periut.retroapi.mixin.gamerule.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retroapi.gamerule.HeldSun;
import com.periut.retroapi.gamerule.RetroGameRules;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The server sends the sun's time once a second. While it is held, that moves the sun and lets the clock run on. */
@Mixin(ClientNetworkHandler.class)
public class HeldSunPacketMixin {
	@WrapOperation(
		method = "onWorldTimeUpdate",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;setTime(J)V")
	)
	private void retroapi$setSun(World world, long time, Operation<Void> original) {
		HeldSun sun = (HeldSun) world.getProperties();
		if (RetroGameRules.getBoolean(RetroGameRules.DO_DAYLIGHT_CYCLE)) {
			sun.retroapi$holdSun(-sun.retroapi$heldSun());
			original.call(world, time);
		} else {
			sun.retroapi$holdSun(HeldSun.dayTime(world) - time);
		}
	}
}
