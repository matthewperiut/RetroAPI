package com.periut.retroapi.mixin.gamemode;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A spectator is not there as far as everything else is concerned: nothing collides with it, nothing
 * pushes it, and it pushes nothing.
 *
 * <p>Terrain is handled by {@code noClip} in the flight mixin; this is the entity half. Without it
 * mobs shove the invisible player around and boats can be stood on from inside a wall.
 *
 * <p>On {@code LivingEntity}, not {@code Entity}: {@code LivingEntity} overrides both checks with
 * {@code !dead} and never calls super, so an injection into {@code Entity}'s versions never runs for a
 * player.
 */
@Mixin(LivingEntity.class)
public class SpectatorCollisionMixin {

	@Inject(method = "isCollidable", at = @At("HEAD"), cancellable = true)
	private void retroapi$spectatorHasNoCollision(CallbackInfoReturnable<Boolean> cir) {
		if (retroapi$isSpectator()) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
	private void retroapi$spectatorIsNotPushed(CallbackInfoReturnable<Boolean> cir) {
		if (retroapi$isSpectator()) {
			cir.setReturnValue(false);
		}
	}

	/**
	 * The other direction: a living entity's own tick shoves every pushable entity it overlaps, and
	 * {@code onCollision} pushes both parties. {@code isPushable} above only stops others starting that
	 * exchange, so the spectator's own tick has to be told the answer is no as well.
	 */
	@ModifyExpressionValue(method = "tickMovement",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isPushable()Z"))
	private boolean retroapi$spectatorPushesNothing(boolean pushable) {
		return pushable && !retroapi$isSpectator();
	}

	@Unique
	private boolean retroapi$isSpectator() {
		return (Object) this instanceof PlayerEntity player
			&& RetroGameModes.get(player.name) == RetroGameMode.SPECTATOR;
	}
}
