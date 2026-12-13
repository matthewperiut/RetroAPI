package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.BlockPredictions;
import com.periut.retronetwork.predict.client.HitFeedback;
import com.periut.retronetwork.predict.debug.PredictBench;

import net.minecraft.client.InteractionManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MultiplayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Break prediction (snapshot before vanilla's local break, register after) and hit feedback. Observes only. */
@Mixin(MultiplayerInteractionManager.class)
public abstract class MultiplayerInteractionManagerMixin extends InteractionManager {

	private MultiplayerInteractionManagerMixin(Minecraft minecraft) {
		super(minecraft);
	}

	@Inject(method = "breakBlock", at = @At("HEAD"))
	private void retronetwork$snapshotBreak(int x, int y, int z, int direction, CallbackInfoReturnable<Boolean> cir) {
		BlockPredictions.beforeBreak(this.minecraft.world, x, y, z);
	}

	@Inject(method = "breakBlock", at = @At("RETURN"))
	private void retronetwork$registerBreak(int x, int y, int z, int direction, CallbackInfoReturnable<Boolean> cir) {
		BlockPredictions.afterBreak(this.minecraft.world, cir.getReturnValueZ());
	}

	/** Bench only: keep a scripted dig going (the mouse button is never really held). Inert otherwise. */
	@Inject(method = "cancelBlockBreaking", at = @At("HEAD"), cancellable = true)
	private void retronetwork$holdBenchDig(CallbackInfo ci) {
		if (PredictBench.ACTIVE && PredictBench.digging()) ci.cancel();
	}

	@Inject(method = "attackEntity", at = @At("TAIL"))
	private void retronetwork$hitFeedback(PlayerEntity player, Entity target, CallbackInfo ci) {
		HitFeedback.onAttack(player, target);
	}
}
