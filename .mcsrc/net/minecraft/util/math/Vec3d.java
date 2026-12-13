package net.minecraft.util.math;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class Vec3d {
	private static List<Vec3d> cache = new ArrayList<>();
	private static int cacheCount = 0;
	public double x;
	public double y;
	public double z;

	public static Vec3d create(double x, double y, double z) {
		return new Vec3d(x, y, z);
	}

	@Environment(EnvType.CLIENT)
	public static void clearCache() {
		cache.clear();
		cacheCount = 0;
	}

	public static void resetCacheCount() {
		cacheCount = 0;
	}

	public static Vec3d createCached(double x, double y, double z) {
		if (cacheCount >= cache.size()) {
			cache.add(create(0.0, 0.0, 0.0));
		}

		return cache.get(cacheCount++).set(x, y, z);
	}

	private Vec3d(double x, double y, double z) {
		if (x == -0.0) {
			x = 0.0;
		}

		if (y == -0.0) {
			y = 0.0;
		}

		if (z == -0.0) {
			z = 0.0;
		}

		this.x = x;
		this.y = y;
		this.z = z;
	}

	private Vec3d set(double x, double y, double z) {
		this.x = x;
		this.y = y;
		this.z = z;
		return this;
	}

	@Environment(EnvType.CLIENT)
	public Vec3d relativize(Vec3d vec) {
		return createCached(vec.x - this.x, vec.y - this.y, vec.z - this.z);
	}

	public Vec3d normalize() {
		double d = MathHelper.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
		return d < 1.0E-4 ? createCached(0.0, 0.0, 0.0) : createCached(this.x / d, this.y / d, this.z / d);
	}

	@Environment(EnvType.CLIENT)
	public Vec3d crossProduct(Vec3d vec) {
		return createCached(this.y * vec.z - this.z * vec.y, this.z * vec.x - this.x * vec.z, this.x * vec.y - this.y * vec.x);
	}

	public Vec3d add(double x, double y, double z) {
		return createCached(this.x + x, this.y + y, this.z + z);
	}

	public double distanceTo(Vec3d vec) {
		double d = vec.x - this.x;
		double e = vec.y - this.y;
		double f = vec.z - this.z;
		return MathHelper.sqrt(d * d + e * e + f * f);
	}

	public double squaredDistanceTo(Vec3d vec) {
		double d = vec.x - this.x;
		double e = vec.y - this.y;
		double f = vec.z - this.z;
		return d * d + e * e + f * f;
	}

	public double squaredDistanceTo(double x, double y, double z) {
		double d = x - this.x;
		double e = y - this.y;
		double f = z - this.z;
		return d * d + e * e + f * f;
	}

	public double length() {
		return MathHelper.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
	}

	public Vec3d interpolateByX(Vec3d vec, double deltaX) {
		double d = vec.x - this.x;
		double e = vec.y - this.y;
		double f = vec.z - this.z;
		if (d * d < 1.0E-7F) {
			return null;
		}

		double g = (deltaX - this.x) / d;
		return !(g < 0.0) && !(g > 1.0) ? createCached(this.x + d * g, this.y + e * g, this.z + f * g) : null;
	}

	public Vec3d interpolateByY(Vec3d vec, double deltaY) {
		double d = vec.x - this.x;
		double e = vec.y - this.y;
		double f = vec.z - this.z;
		if (e * e < 1.0E-7F) {
			return null;
		}

		double g = (deltaY - this.y) / e;
		return !(g < 0.0) && !(g > 1.0) ? createCached(this.x + d * g, this.y + e * g, this.z + f * g) : null;
	}

	public Vec3d interpolateByZ(Vec3d vec, double deltaZ) {
		double d = vec.x - this.x;
		double e = vec.y - this.y;
		double f = vec.z - this.z;
		if (f * f < 1.0E-7F) {
			return null;
		}

		double g = (deltaZ - this.z) / f;
		return !(g < 0.0) && !(g > 1.0) ? createCached(this.x + d * g, this.y + e * g, this.z + f * g) : null;
	}

	@Override
	public String toString() {
		return "(" + this.x + ", " + this.y + ", " + this.z + ")";
	}

	@Environment(EnvType.CLIENT)
	public void rotateX(float angle) {
		float f2 = MathHelper.cos(angle);
		float g = MathHelper.sin(angle);
		double d = this.x;
		double e = this.y * f2 + this.z * g;
		double f6 = this.z * f2 - this.y * g;
		this.x = d;
		this.y = e;
		this.z = f6;
	}

	@Environment(EnvType.CLIENT)
	public void rotateY(float angle) {
		float f2 = MathHelper.cos(angle);
		float g = MathHelper.sin(angle);
		double d = this.x * f2 + this.z * g;
		double e = this.y;
		double f6 = this.z * f2 - this.x * g;
		this.x = d;
		this.y = e;
		this.z = f6;
	}
}
