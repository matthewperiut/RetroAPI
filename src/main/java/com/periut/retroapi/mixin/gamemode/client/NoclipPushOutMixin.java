package com.periut.retroapi.mixin.gamemode.client;

import com.periut.retroapi.gamemode.RetroFlight;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Inside a wall in spectator or {@code /noclip}, the client no longer shoves the player sideways out
 * of it. Beta's {@code pushOutOfBlock} runs every tick regardless of {@code noClip}; modern skips its
 * equivalent ({@code moveTowardsClosestSpace}) when the player has no physics.
 */
@Mixin(ClientPlayerEntity.class)
public class NoclipPushOutMixin {

	@Inject(method = "pushOutOfBlock", at = @At("HEAD"), cancellable = true)
	private void retroapi$noPushOutWhileNoclip(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
		if (RetroFlight.ignoresBlocks((ClientPlayerEntity) (Object) this)) {
			cir.setReturnValue(false);
		}
	}
}
