package com.periut.retroapi.mixin.event.client;

import com.periut.retroapi.event.EventFactory;
import com.periut.retroapi.event.client.ClientTick;
import com.periut.retroapi.event.client.KeyBind;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fires {@link ClientTick} and {@link KeyBind} from {@code Minecraft.tick()}. */
@Mixin(Minecraft.class)
public class MinecraftTickEventMixin {
	/** First client tick: every init stage has run, so registration closes here. */
	@Inject(method = "tick()V", at = @At("HEAD"))
	private void retroapi$freezeEvents(CallbackInfo ci) {
		EventFactory.freeze();
	}

	@Inject(method = "tick()V", at = @At("TAIL"))
	private void retroapi$fireClientTick(CallbackInfo ci) {
		ClientTick.EVENT.invoker().onClientTick((Minecraft) (Object) this);
	}

	/**
	 * Inside vanilla's {@code while (Keyboard.next())} loop, right after it forwards the key to the
	 * player and before it handles the key itself (screens, pause, hotbar).
	 */
	@Inject(method = "tick()V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/entity/player/ClientPlayerEntity;updateKey(IZ)V", shift = At.Shift.AFTER))
	private void retroapi$fireKeyBind(CallbackInfo ci) {
		if (Keyboard.getEventKeyState()) {
			KeyBind.EVENT.invoker().onKeyPressed((Minecraft) (Object) this, Keyboard.getEventKey());
		}
	}
}
