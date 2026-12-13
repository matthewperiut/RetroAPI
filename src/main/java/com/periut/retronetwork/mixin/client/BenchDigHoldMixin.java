package com.periut.retronetwork.mixin.client;

import com.periut.retronetwork.debug.client.NetBench;

import net.minecraft.client.MultiplayerInteractionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Benchmark only: {@code Minecraft.tick} cancels block breaking every tick the mouse button is up, which a
 * scripted dig never holds. Keeps the dig going while {@link NetBench} is digging; inert otherwise.
 */
@Mixin(MultiplayerInteractionManager.class)
public abstract class BenchDigHoldMixin {

	@Inject(method = "cancelBlockBreaking", at = @At("HEAD"), cancellable = true)
	private void retronetwork$holdBenchDig(CallbackInfo ci) {
		if (NetBench.ACTIVE && NetBench.digging()) ci.cancel();
	}
}
