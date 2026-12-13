package com.periut.retronetwork.predict.client;

import com.periut.retronetwork.predict.PredictConfig;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;

/**
 * One hit, one camera tilt. A hit on the local player reaches it as two packets: EntityStatus 2 (sound, flash)
 * and the health update, which both set {@code hurtTime = 10}. They are sent at different points of the server
 * tick, so they often land a tick apart and the second one restarts the tilt that is already playing (measured:
 * 1 restart in 6 hits at 0 ms). The server gives no new hurt within its 10-tick cooldown, and the tilt lasts
 * those same 10 ticks, so a reset while a tilt is running is always the second half of the same hit; it is
 * undone. Client-only.
 */
public final class HurtTilt {

	private HurtTilt() {}

	private static int before = -1;

	/** RetroNetwork servers send the hurt direction (HURT): what singleplayer's damage() computes. */
	public static void direction(LivingEntity player, float dir) {
		if (PredictConfig.on(PredictConfig.PREDICT.hurtDirection)) player.damagedSwingDir = dir;
	}

	public static void before(LivingEntity entity) {
		before = entity instanceof ClientPlayerEntity && entity.world != null && entity.world.isRemote ? entity.hurtTime : -1;
	}

	public static void after(LivingEntity entity) {
		int was = before;
		before = -1;
		if (was <= 0 || !(entity instanceof ClientPlayerEntity) || !PredictConfig.on(PredictConfig.PREDICT.singleHurtTilt)) return;
		// only the timer: damagedTime is the tilt's length (10) and dividing by a shortened one restarts the
		// curve at its end, a second jiggle
		if (entity.hurtTime > was) entity.hurtTime = was;
	}
}
