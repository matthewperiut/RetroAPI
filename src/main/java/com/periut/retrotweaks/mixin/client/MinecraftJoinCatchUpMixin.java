package com.periut.retrotweaks.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.periut.retrotweaks.config.Config;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.util.Timer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Joining a world takes a few hundred ms inside one tick: the world, its renderer and the player are
 * made, and vanilla runs a full GC. The frame timer then counts that time as owed and the next frame runs
 * up to ten catch-up ticks, a second hitch right after the first. Nothing in a world that did not exist
 * yet is owed time, so the timer starts counting once the tick that joined is over. Vanilla already does the
 * same for any gap over a second (see {@code Timer.advance}); this covers the shorter ones.
 */
@Environment(EnvType.CLIENT)
@Mixin(Minecraft.class)
public class MinecraftJoinCatchUpMixin {

	@Shadow private Timer timer;

	/** A world was set during this tick: restart the clock once the tick (the rest of the join) is over. */
	@Unique private boolean retrotweaks$restartClock;

	@Inject(method = "setWorld(Lnet/minecraft/world/World;Ljava/lang/String;Lnet/minecraft/entity/player/PlayerEntity;)V", at = @At("TAIL"))
	private void retrotweaks$noCatchUpForJoin(World world, String message, PlayerEntity player, CallbackInfo ci) {
		if (world != null && Boolean.TRUE.equals(Config.SYSTEM.noJoinCatchUp)) {
			this.retrotweaks$restartClock = true;
		}
	}

	/** Vanilla's full GC when a world is set; it is 50-275 ms of the join tick. Leaving a world (null) still collects. */
	@WrapOperation(method = "setWorld(Lnet/minecraft/world/World;Ljava/lang/String;Lnet/minecraft/entity/player/PlayerEntity;)V",
		at = @At(value = "INVOKE", target = "Ljava/lang/System;gc()V"))
	private void retrotweaks$skipJoinGc(Operation<Void> original, World world) {
		if (world != null && Boolean.TRUE.equals(Config.SYSTEM.skipJoinGc)) {
			return;
		}
		original.call();
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void retrotweaks$restartClockAfterJoin(CallbackInfo ci) {
		if (!this.retrotweaks$restartClock || this.timer == null) {
			return;
		}
		this.retrotweaks$restartClock = false;
		TimerAccessor clock = (TimerAccessor) this.timer;
		clock.retrotweaks$setTimeSec(System.nanoTime() / 1000000L / 1000.0);
		clock.retrotweaks$setPrevTickTime(System.currentTimeMillis());
	}
}
