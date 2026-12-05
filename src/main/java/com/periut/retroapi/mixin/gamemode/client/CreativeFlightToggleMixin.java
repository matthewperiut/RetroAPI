package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.gamemode.GameModeNetworking;
import com.periut.retroapi.gamemode.RetroGameModes;
import com.periut.retroapi.mixin.gamemode.LivingEntityJumpInvoker;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Double-tap jump toggles creative flight, as it has since 1.0.
 *
 * <p>The tap is only detectable on the client, so the decision is made here and sent on as a request;
 * the server checks the player may fly before believing it.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class CreativeFlightToggleMixin {

	/** Modern's window: a second tap within this many ticks counts as a double-tap. */
	private static final int DOUBLE_TAP_TICKS = 7;

	@Unique private boolean retroapi$wasJumping;
	@Unique private int retroapi$ticksSinceJumpTap = DOUBLE_TAP_TICKS + 1;

	@Inject(method = "tickMovement", at = @At("HEAD"))
	private void retroapi$flightToggle(CallbackInfo ci) {
		ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;
		boolean jumping = player.input != null && player.input.jumping;
		// May-fly, not creative: /fly hands the same double-tap to a survival or adventure player.
		if (!RetroGameModes.mayFly(player.name)) {
			retroapi$wasJumping = jumping;
			return;
		}

		if (retroapi$ticksSinceJumpTap <= DOUBLE_TAP_TICKS) {
			retroapi$ticksSinceJumpTap++;
		}

		if (jumping && !retroapi$wasJumping) {
			if (retroapi$ticksSinceJumpTap <= DOUBLE_TAP_TICKS) {
				final boolean wasFlying = RetroGameModes.isFlying(player.name);
				GameModeNetworking.requestFlightToggle();

				// Modern's kick off the ground ("if (flying && onGround()) jumpFromGround()"): without it,
				// take-off from a standstill starts with no vertical momentum. Flight's 0.6 vertical
				// friction bleeds the jump away over the next few ticks.
				if (!wasFlying && player.onGround && RetroGameModes.isFlying(player.name)) {
					((LivingEntityJumpInvoker) player).retroapi$jump();
				}

				retroapi$ticksSinceJumpTap = DOUBLE_TAP_TICKS + 1;
			} else {
				retroapi$ticksSinceJumpTap = 0;
			}
		}

		retroapi$wasJumping = jumping;
	}
}
