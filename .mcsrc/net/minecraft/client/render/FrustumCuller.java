package net.minecraft.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Box;

@Environment(EnvType.CLIENT)
public class FrustumCuller implements Culler {
	private FrustumData frustum = Frustum.getInstance();
	private double offsetX;
	private double offsetY;
	private double offsetZ;

	@Override
	public void prepare(double offsetX, double offsetY, double offsetZ) {
		this.offsetX = offsetX;
		this.offsetY = offsetY;
		this.offsetZ = offsetZ;
	}

	public boolean intersectsFrustum(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		return this.frustum.intersects(minX - this.offsetX, minY - this.offsetY, minZ - this.offsetZ, maxX - this.offsetX, maxY - this.offsetY, maxZ - this.offsetZ);
	}

	@Override
	public boolean isVisible(Box box) {
		return this.intersectsFrustum(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
	}
}
