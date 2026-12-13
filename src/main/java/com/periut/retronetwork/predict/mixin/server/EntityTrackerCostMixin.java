package com.periut.retronetwork.predict.mixin.server;

import com.periut.retronetwork.predict.debug.PredictBenchServer;

import net.minecraft.server.entity.EntityTracker;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bench only ({@code -Dretronetwork.predict.bench.cost}): time spent in the entity tracker. */
@Mixin(EntityTracker.class)
public class EntityTrackerCostMixin {

	@Inject(method = "tick", at = @At("HEAD"))
	private void retronetwork$costStart(CallbackInfo ci) {
		if (PredictBenchServer.COST) PredictBenchServer.trackerStart();
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void retronetwork$costEnd(CallbackInfo ci) {
		if (PredictBenchServer.COST) PredictBenchServer.trackerEnd();
	}
}
