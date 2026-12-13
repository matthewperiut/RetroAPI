package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.PredictClient;
import com.periut.retronetwork.predict.debug.PredictBench;

import net.minecraft.client.render.GameRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Right before a frame: re-show predicted blocks that a packet applied since the last tick overwrote. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {

	@Inject(method = "onFrameUpdate", at = @At("HEAD"))
	private void retronetwork$sweepPredictions(float tickDelta, CallbackInfo ci) {
		PredictClient.beforeFrame();
		com.periut.retronetwork.predict.client.MobSounds.flush();
	}

	@Inject(method = "onFrameUpdate", at = @At("TAIL"))
	private void retronetwork$benchCapture(float tickDelta, CallbackInfo ci) {
		if (PredictBench.ACTIVE) {
			PredictBench.afterFrame(((GameRendererAccessor) this).retronetwork$getMinecraft());
			com.periut.retronetwork.predict.debug.PredictBenchCombat.afterFrame(((GameRendererAccessor) this).retronetwork$getMinecraft(), tickDelta);
			com.periut.retronetwork.predict.debug.PredictBenchFeel.afterFrame(((GameRendererAccessor) this).retronetwork$getMinecraft(), tickDelta);
			com.periut.retronetwork.predict.debug.PredictBenchItems.afterFrame(((GameRendererAccessor) this).retronetwork$getMinecraft(), tickDelta);
			com.periut.retronetwork.predict.debug.PredictBenchArrows.afterFrame(((GameRendererAccessor) this).retronetwork$getMinecraft(), tickDelta);
		}
	}
}
