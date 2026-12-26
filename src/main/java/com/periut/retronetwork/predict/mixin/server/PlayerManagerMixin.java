package com.periut.retronetwork.predict.mixin.server;

import com.periut.retronetwork.predict.debug.PredictBenchPipes;
import com.periut.retronetwork.predict.debug.PredictBenchServer;
import com.periut.retronetwork.predict.server.PredictServer;
import com.periut.retronetwork.tracking.mixin.server.MinecraftServerTicksAccessor;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prediction acks go out right after the ChunkMap flush, behind the block changes they vouch for. */
@Mixin(PlayerManager.class)
public class PlayerManagerMixin {

	@Shadow private MinecraftServer server;

	@Inject(method = "updateAllChunks", at = @At("TAIL"))
	private void retronetwork$sendPredictionAcks(CallbackInfo ci) {
		PredictServer.flush(((MinecraftServerTicksAccessor) this.server).retronetwork$getTicks());
		if (PredictBenchServer.ACTIVE) PredictBenchServer.tick(((PlayerManager) (Object) this).players);
		if (PredictBenchPipes.ACTIVE) PredictBenchPipes.tick(((PlayerManager) (Object) this).players);
		if (com.periut.retronetwork.predict.debug.PredictBenchItemsWorld.SERVER) com.periut.retronetwork.predict.debug.PredictBenchItemsWorld.serverTick(((PlayerManager) (Object) this).players);
		if (PredictBenchServer.HEAL) PredictBenchServer.heal(((PlayerManager) (Object) this).players);
	}
}
