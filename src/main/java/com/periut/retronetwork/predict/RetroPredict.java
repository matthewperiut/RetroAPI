package com.periut.retronetwork.predict;

import com.periut.retroapi.entrypoint.RetroModInitializer;

import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.TntEntity;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * RetroNetwork client prediction: block breaks held until the server's barrier, dropped items thrown at
 * once and handed over to the server's entity, hit feedback, and smoothed entity corrections. Design and
 * reconciliation rules: {@code docs/retronetwork-prediction.md}.
 */
public final class RetroPredict implements RetroModInitializer {

	public static final Logger LOGGER = LogManager.getLogger("RetroNetwork/Predict");

	@Override
	public void initRetro() {
		PredictChannels.init();
		if (com.periut.retronetwork.predict.debug.GroundTrace.ACTIVE)
			com.periut.retroapi.event.ServerTick.EVENT.register(w -> com.periut.retronetwork.predict.debug.GroundTrace.log("S", w));
		RetroPrediction.smoothEntity(ItemEntity.class);
		RetroPrediction.smoothEntity(FallingBlockEntity.class);
		RetroPrediction.smoothEntity(TntEntity.class);
		// Projectiles: a predicted throw runs ahead of the server's copy, whose updates are then glided to.
		RetroPrediction.smoothEntity(net.minecraft.entity.projectile.ArrowEntity.class);
		RetroPrediction.smoothEntity(net.minecraft.entity.projectile.thrown.SnowballEntity.class);
		RetroPrediction.smoothEntity(net.minecraft.entity.projectile.thrown.EggEntity.class);
	}

	private static final boolean LOG_PROPERTY = Boolean.getBoolean("retronetwork.predict.log");

	public static void log(String message) {
		if (LOG_PROPERTY || Boolean.TRUE.equals(PredictConfig.PREDICT.log)) {
			LOGGER.info(message);
		}
	}
}
