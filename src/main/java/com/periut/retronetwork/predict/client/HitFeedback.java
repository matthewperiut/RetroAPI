package com.periut.retronetwork.predict.client;

import com.periut.retronetwork.predict.PredictConfig;
import com.periut.retronetwork.predict.RetroPredict;
import com.periut.retronetwork.predict.mixin.client.LivingEntityInvoker;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Hit feedback: the red flash, the swing of the legs and the hurt sound play the moment you hit a mob (or another
 * player, when the server said PvP is on), not a round trip later. Modern Minecraft does not do this (its
 * {@code hurtClient} returns false and the flash waits for {@code ClientboundHurtAnimationPacket}). Purely cosmetic, so it needs no packets and works on any server. The server's own
 * EntityStatus 2 for the hit is then applied without its sound; a hit the server refused just ends its flash.
 */
public final class HitFeedback {

	private HitFeedback() {}

	/** The server's status for a predicted hit is expected within this many ticks. */
	private static final int WINDOW = 20;

	private static final Map<Integer, Integer> PREDICTED = new HashMap<>();
	private static final Random RANDOM = new Random();

	static void clear() {
		PREDICTED.clear();
	}

	/** Tail of MultiplayerInteractionManager.attackEntity. */
	public static void onAttack(PlayerEntity player, Entity target) {
		if (!PredictConfig.on(PredictConfig.PREDICT.hitFeedback)) return;
		if (!(target instanceof LivingEntity living) || target == player) return;
		// Other players only when a RetroNetwork server said PvP is on: with PvP off the server refuses the hit,
		// and a vanilla server cannot tell us, so nothing is shown there before the server's own status.
		if (target instanceof PlayerEntity && !(PredictConfig.on(PredictConfig.PREDICT.hitFeedbackPlayers) && PredictClient.serverPvp())) return;
		if (!target.world.isRemote || living.dead || living.health <= 0) return;
		// The server ignores hits while the target's hurt cooldown is in its first half; so does the prediction.
		if (living.hearts > living.maxHealth / 2.0F) return;

		living.walkAnimationSpeed = 1.5F;
		living.hearts = living.maxHealth;
		living.hurtTime = living.damagedTime = 10;
		living.damagedSwingDir = 0.0F;
		LivingEntityInvoker invoker = (LivingEntityInvoker) living;
		String sound = invoker.retronetwork$getHurtSound();
		if (sound != null) {
			MobSounds.playHurt(living, sound, invoker.retronetwork$getSoundVolume(),
				(RANDOM.nextFloat() - RANDOM.nextFloat()) * 0.2F + 1.0F);
		}
		PREDICTED.put(living.id, PredictClient.tick);
		RemoteMotion.predictKnockback(player, living);
		RetroPredict.log("hit predicted on " + living.id);
	}

	/**
	 * Head of LivingEntity.processServerEntityStatus. True when status 2 confirms a predicted hit; the
	 * caller then applies it without the sound that already played.
	 */
	public static boolean confirm(LivingEntity living, byte status) {
		if (status != 2 || PREDICTED.isEmpty()) return false;
		Integer at = PREDICTED.remove(living.id);
		if (at == null || PredictClient.tick - at > WINDOW) return false;
		living.walkAnimationSpeed = 1.5F;
		living.hearts = living.maxHealth;
		living.hurtTime = living.damagedTime = 10;
		living.damagedSwingDir = 0.0F;
		rttSample(PredictClient.tick - at);
		RemoteMotion.confirmKnockback(living);
		RetroPredict.log("hit confirmed on " + living.id + " after " + (PredictClient.tick - at) + "t");
		return true;
	}

	/** Round trip in client ticks, from hit confirmations (click to status 2); 3 until measured. */
	private static float rttTicks = 3.0F;
	private static boolean rttMeasured;

	static void rttSample(int ticks) {
		if (ticks < 0 || ticks > 40) return;
		rttTicks = rttMeasured ? rttTicks * 0.7F + ticks * 0.3F : ticks;
		rttMeasured = true;
	}

	public static float rttTicks() {
		return rttTicks;
	}

	static void tick() {
		if (!PREDICTED.isEmpty()) {
			PREDICTED.values().removeIf(at -> PredictClient.tick - at > WINDOW);
		}
	}
}
