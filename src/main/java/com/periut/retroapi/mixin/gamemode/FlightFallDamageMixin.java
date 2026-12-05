package com.periut.retroapi.mixin.gamemode;

import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Anyone who may fly takes no fall damage, which is modern's rule rather than a special case for
 * creative.
 *
 * <p>Modern's {@code Player.causeFallDamage} returns early on {@code abilities.mayfly}; doing the
 * same means a survival player given {@code /fly} is protected too, including the landing after they
 * switch flight off mid-air, and loses the protection the moment the permission is taken away.
 */
@Mixin(PlayerEntity.class)
public class FlightFallDamageMixin {

	@Inject(method = "onLanding", at = @At("HEAD"), cancellable = true)
	private void retroapi$noFallDamageWhileAllowedToFly(float fallDistance, CallbackInfo ci) {
		if (RetroGameModes.mayFly((PlayerEntity) (Object) this)) {
			ci.cancel();
		}
	}
}
