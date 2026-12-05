package com.periut.retroapi.mixin.gamemode;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mobs lose interest in a creative or spectating player, as they do in modern.
 *
 * <p>Two halves, both needed: {@code tickLiving} opens by asking {@code getTargetInRange} whenever
 * it holds no target, so clearing the field alone just hands the same player straight back and the
 * mob still paths to them. Rejecting the answer as it is returned is what stops the pathing.
 *
 * <p>Both sit on {@link MobEntity} rather than where targets are chosen: every mob (vanilla or
 * modded) picks its own way, but all are overrides of that one method called from this one tick.
 * Slimes and ghasts do not extend {@link MobEntity} and are not covered.
 *
 * <p>Nothing is remembered between ticks, so the target is re-acquired once the player leaves creative.
 */
@Mixin(MobEntity.class)
public class CreativeNotTargetedMixin {

	@Shadow protected Entity target;

	@Inject(method = "tickLiving", at = @At("HEAD"))
	private void retroapi$forgetCreativePlayers(CallbackInfo ci) {
		if (retroapi$isOffLimits(target)) {
			target = null;
		}
	}

	@ModifyExpressionValue(
		method = "tickLiving",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getTargetInRange()Lnet/minecraft/entity/Entity;"))
	private Entity retroapi$dontAcquireCreativePlayers(Entity found) {
		return retroapi$isOffLimits(found) ? null : found;
	}

	@Unique
	private static boolean retroapi$isOffLimits(Entity entity) {
		if (!(entity instanceof PlayerEntity player)) {
			return false;
		}

		final RetroGameMode mode = RetroGameModes.get(player);
		return mode == RetroGameMode.CREATIVE || mode == RetroGameMode.SPECTATOR;
	}
}
