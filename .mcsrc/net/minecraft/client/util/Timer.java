package net.minecraft.client.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Timer {
	public float tps;
	private double timeSec;
	public int ticksThisFrame;
	public float partialTick;
	public float tpsScale = 1.0F;
	public float tickDelta = 0.0F;
	private long prevTickTime;
	private long prevCorrectionTime;
	private long cooldownTickTime;
	private double tickTimeCorrection = 1.0;

	public Timer(float tps) {
		this.tps = tps;
		this.prevTickTime = System.currentTimeMillis();
		this.prevCorrectionTime = System.nanoTime() / 1000000L;
	}

	public void advance() {
		long l = System.currentTimeMillis();
		long m = l - this.prevTickTime;
		long n = System.nanoTime() / 1000000L;
		double d = n / 1000.0;
		if (m > 1000L) {
			this.timeSec = d;
		} else if (m < 0L) {
			this.timeSec = d;
		} else {
			this.cooldownTickTime += m;
			if (this.cooldownTickTime > 1000L) {
				long o = n - this.prevCorrectionTime;
				double f = (double)this.cooldownTickTime / o;
				this.tickTimeCorrection = this.tickTimeCorrection + (f - this.tickTimeCorrection) * 0.2F;
				this.prevCorrectionTime = n;
				this.cooldownTickTime = 0L;
			}

			if (this.cooldownTickTime < 0L) {
				this.prevCorrectionTime = n;
			}
		}

		this.prevTickTime = l;
		double e = (d - this.timeSec) * this.tickTimeCorrection;
		this.timeSec = d;
		if (e < 0.0) {
			e = 0.0;
		}

		if (e > 1.0) {
			e = 1.0;
		}

		this.tickDelta = (float)(this.tickDelta + e * this.tpsScale * this.tps);
		this.ticksThisFrame = (int)this.tickDelta;
		this.tickDelta = this.tickDelta - this.ticksThisFrame;
		if (this.ticksThisFrame > 10) {
			this.ticksThisFrame = 10;
		}

		this.partialTick = this.tickDelta;
	}
}
