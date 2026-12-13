package net.minecraft.client.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SmoothUtil {
	private float actualSum;
	private float smoothSum;
	private float movementLatency;

	public float smooth(float original, float smoother) {
		this.actualSum += original;
		original = (this.actualSum - this.smoothSum) * smoother;
		this.movementLatency = this.movementLatency + (original - this.movementLatency) * 0.5F;
		if (original > 0.0F && original > this.movementLatency || original < 0.0F && original < this.movementLatency) {
			original = this.movementLatency;
		}

		this.smoothSum += original;
		return original;
	}
}
