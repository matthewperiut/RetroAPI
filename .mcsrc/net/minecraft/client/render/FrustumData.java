package net.minecraft.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class FrustumData {
	public float[][] frustum = new float[16][16];
	public float[] projectionMatrix = new float[16];
	public float[] modelMatrix = new float[16];
	public float[] clipMatrix = new float[16];

	public boolean intersects(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		for (int i = 0; i < 6; i++) {
			if (!(this.frustum[i][0] * minX + this.frustum[i][1] * minY + this.frustum[i][2] * minZ + this.frustum[i][3] > 0.0)
				&& !(this.frustum[i][0] * maxX + this.frustum[i][1] * minY + this.frustum[i][2] * minZ + this.frustum[i][3] > 0.0)
				&& !(this.frustum[i][0] * minX + this.frustum[i][1] * maxY + this.frustum[i][2] * minZ + this.frustum[i][3] > 0.0)
				&& !(this.frustum[i][0] * maxX + this.frustum[i][1] * maxY + this.frustum[i][2] * minZ + this.frustum[i][3] > 0.0)
				&& !(this.frustum[i][0] * minX + this.frustum[i][1] * minY + this.frustum[i][2] * maxZ + this.frustum[i][3] > 0.0)
				&& !(this.frustum[i][0] * maxX + this.frustum[i][1] * minY + this.frustum[i][2] * maxZ + this.frustum[i][3] > 0.0)
				&& !(this.frustum[i][0] * minX + this.frustum[i][1] * maxY + this.frustum[i][2] * maxZ + this.frustum[i][3] > 0.0)
				&& !(this.frustum[i][0] * maxX + this.frustum[i][1] * maxY + this.frustum[i][2] * maxZ + this.frustum[i][3] > 0.0)) {
				return false;
			}
		}

		return true;
	}
}
