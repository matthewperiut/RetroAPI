package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.DropPredictions;

import net.minecraft.client.network.MultiplayerClientPlayerEntity;

import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drop prediction. Cancels vanilla's PlayerAction 4 only when the prediction sent its own request (DROP on a
 * RetroNetwork server, or the same vanilla packet elsewhere). Ctrl+drop is left to RetroTweaks' whole-stack drop.
 */
@Mixin(value = MultiplayerClientPlayerEntity.class, priority = 1500)
public class MultiplayerClientPlayerEntityMixin {

	@Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
	private void retronetwork$predictDrop(CallbackInfo ci) {
		if (Keyboard.isCreated() && (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL))) {
			return;
		}
		if (DropPredictions.predictDrop((MultiplayerClientPlayerEntity) (Object) this)) {
			ci.cancel();
		}
	}
}
