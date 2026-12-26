package com.periut.retroapi.mixin.gamemode;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.periut.retroapi.gamemode.RetroFlight;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A flying player is not carried by water currents. Modern's {@code Player.isPushedByFluid} is
 * {@code !abilities.flying}; beta has no such check, so a spectator drifts along any flowing water
 * it passes through.
 *
 * <p>Only the push is dropped: the method still reports "in water", so nothing else changes.
 */
@Mixin(World.class)
public class FlightFluidPushMixin {

	@ModifyExpressionValue(method = "updateMovementInFluid",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/Vec3d;length()D"))
	private double retroapi$noCurrentWhileFlying(double length, Box box, Material material, Entity entity) {
		return entity instanceof PlayerEntity player && RetroFlight.isFlying(player) ? 0.0 : length;
	}
}
