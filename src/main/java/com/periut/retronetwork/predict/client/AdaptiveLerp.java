package com.periut.retronetwork.predict.client;

import com.periut.retronetwork.predict.PredictConfig;

import net.minecraft.entity.LivingEntity;

/**
 * Lerp length for remote mobs and players, from how often their position packets really arrive.
 *
 * <p>Vanilla lerps every update over a fixed 3 ticks. Mobs are tracked every 3 ticks and players every 2, and
 * on a real connection packets bunch up and spread out: when the next update is late the lerp has already
 * finished and the entity stands still for a tick, then the late packet jumps it. Here each entity keeps a
 * running average of its update interval and lerps over that interval plus one tick (2 to 6), so motion runs
 * on until the next update instead of stalling. A gap over 10 ticks (the entity stood still, nothing was
 * sent) is not counted, so a mob that starts walking again is not slowed down.
 */
public final class AdaptiveLerp {

	private AdaptiveLerp() {}

	/** Duck interface on LivingEntity: the last update's client tick and the running interval average. */
	public interface Tracked {
		int[] retronetwork$lerpLast();

		float[] retronetwork$lerpAverage();
	}

	private static final int MIN = 3, MAX = 10, IDLE_GAP = 12;

	/** The measured ticks between this entity's position packets (3, vanilla's mob interval, until measured). */
	public static int interval(LivingEntity entity) {
		float a = ((Tracked) entity).retronetwork$lerpAverage()[0];
		return a == 0.0F ? 3 : Math.max(1, Math.round(a));
	}

	/** The lerp steps the entity's next position packet will get. */
	public static int expectedSteps(LivingEntity entity) {
		float a = ((Tracked) entity).retronetwork$lerpAverage()[0];
		if (a == 0.0F || !PredictConfig.on(PredictConfig.PREDICT.adaptiveLerp)) return 3;
		return Math.max(MIN, Math.min(MAX, Math.round(a) + 1));
	}

	/** Called with the steps a position packet asked for; returns the steps to use. */
	public static int steps(LivingEntity entity, int requested) {
		if (entity == null || entity.world == null || !entity.world.isRemote) return requested;
		Tracked t = (Tracked) entity;
		int now = PredictClient.tick;
		int[] last = t.retronetwork$lerpLast();
		float[] avg = t.retronetwork$lerpAverage();
		int interval = last[0] == 0 ? 0 : now - last[0];
		last[0] = now;
		if (interval >= 1 && interval <= IDLE_GAP) {
			avg[0] = avg[0] == 0.0F ? interval : avg[0] * 0.75F + interval * 0.25F;
		}
		if (requested != 3 || avg[0] == 0.0F || !PredictConfig.on(PredictConfig.PREDICT.adaptiveLerp)) {
			return requested;
		}
		return Math.max(MIN, Math.min(MAX, Math.round(avg[0]) + 1));
	}
}
