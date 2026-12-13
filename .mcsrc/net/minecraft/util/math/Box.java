package net.minecraft.util.math;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.hit.HitResult;

public class Box {
	private static List<Box> cache = new ArrayList<>();
	private static int cacheCount = 0;
	public double minX;
	public double minY;
	public double minZ;
	public double maxX;
	public double maxY;
	public double maxZ;

	public static Box create(double x1, double y1, double z1, double x2, double y2, double z2) {
		return new Box(x1, y1, z1, x2, y2, z2);
	}

	@Environment(EnvType.CLIENT)
	public static void clearCache() {
		cache.clear();
		cacheCount = 0;
	}

	public static void resetCacheCount() {
		cacheCount = 0;
	}

	public static Box createCached(double x1, double y1, double z1, double x2, double y2, double z2) {
		if (cacheCount >= cache.size()) {
			cache.add(create(0.0, 0.0, 0.0, 0.0, 0.0, 0.0));
		}

		return cache.get(cacheCount++).set(x1, y1, z1, x2, y2, z2);
	}

	private Box(double x1, double y1, double z1, double x2, double y2, double z2) {
		this.minX = x1;
		this.minY = y1;
		this.minZ = z1;
		this.maxX = x2;
		this.maxY = y2;
		this.maxZ = z2;
	}

	public Box set(double x1, double y1, double z1, double x2, double y2, double z2) {
		this.minX = x1;
		this.minY = y1;
		this.minZ = z1;
		this.maxX = x2;
		this.maxY = y2;
		this.maxZ = z2;
		return this;
	}

	public Box stretch(double x, double y, double z) {
		double d = this.minX;
		double e = this.minY;
		double f = this.minZ;
		double g = this.maxX;
		double h = this.maxY;
		double i = this.maxZ;
		if (x < 0.0) {
			d += x;
		}

		if (x > 0.0) {
			g += x;
		}

		if (y < 0.0) {
			e += y;
		}

		if (y > 0.0) {
			h += y;
		}

		if (z < 0.0) {
			f += z;
		}

		if (z > 0.0) {
			i += z;
		}

		return createCached(d, e, f, g, h, i);
	}

	public Box expand(double x, double y, double z) {
		double d = this.minX - x;
		double e = this.minY - y;
		double f = this.minZ - z;
		double g = this.maxX + x;
		double h = this.maxY + y;
		double i = this.maxZ + z;
		return createCached(d, e, f, g, h, i);
	}

	public Box offset(double x, double y, double z) {
		return createCached(this.minX + x, this.minY + y, this.minZ + z, this.maxX + x, this.maxY + y, this.maxZ + z);
	}

	public double getXOffset(Box box, double x) {
		if (box.maxY <= this.minY || box.minY >= this.maxY) {
			return x;
		}

		if (!(box.maxZ <= this.minZ) && !(box.minZ >= this.maxZ)) {
			if (x > 0.0 && box.maxX <= this.minX) {
				double d = this.minX - box.maxX;
				if (d < x) {
					x = d;
				}
			}

			if (x < 0.0 && box.minX >= this.maxX) {
				double e = this.maxX - box.minX;
				if (e > x) {
					x = e;
				}
			}

			return x;
		} else {
			return x;
		}
	}

	public double getYOffset(Box box, double y) {
		if (box.maxX <= this.minX || box.minX >= this.maxX) {
			return y;
		}

		if (!(box.maxZ <= this.minZ) && !(box.minZ >= this.maxZ)) {
			if (y > 0.0 && box.maxY <= this.minY) {
				double d = this.minY - box.maxY;
				if (d < y) {
					y = d;
				}
			}

			if (y < 0.0 && box.minY >= this.maxY) {
				double e = this.maxY - box.minY;
				if (e > y) {
					y = e;
				}
			}

			return y;
		} else {
			return y;
		}
	}

	public double getZOffset(Box box, double z) {
		if (box.maxX <= this.minX || box.minX >= this.maxX) {
			return z;
		}

		if (!(box.maxY <= this.minY) && !(box.minY >= this.maxY)) {
			if (z > 0.0 && box.maxZ <= this.minZ) {
				double d = this.minZ - box.maxZ;
				if (d < z) {
					z = d;
				}
			}

			if (z < 0.0 && box.minZ >= this.maxZ) {
				double e = this.maxZ - box.minZ;
				if (e > z) {
					z = e;
				}
			}

			return z;
		} else {
			return z;
		}
	}

	public boolean intersects(Box box) {
		if (box.maxX <= this.minX || box.minX >= this.maxX) {
			return false;
		} else {
			return box.maxY <= this.minY || box.minY >= this.maxY ? false : !(box.maxZ <= this.minZ) && !(box.minZ >= this.maxZ);
		}
	}

	public Box translate(double x, double y, double z) {
		this.minX += x;
		this.minY += y;
		this.minZ += z;
		this.maxX += x;
		this.maxY += y;
		this.maxZ += z;
		return this;
	}

	public boolean contains(Vec3d pos) {
		if (pos.x <= this.minX || pos.x >= this.maxX) {
			return false;
		} else {
			return pos.y <= this.minY || pos.y >= this.maxY ? false : !(pos.z <= this.minZ) && !(pos.z >= this.maxZ);
		}
	}

	@Environment(EnvType.CLIENT)
	public double getAverageSideLength() {
		double d = this.maxX - this.minX;
		double e = this.maxY - this.minY;
		double f = this.maxZ - this.minZ;
		return (d + e + f) / 3.0;
	}

	public Box contract(double x, double y, double z) {
		double d = this.minX + x;
		double e = this.minY + y;
		double f = this.minZ + z;
		double g = this.maxX - x;
		double h = this.maxY - y;
		double i = this.maxZ - z;
		return createCached(d, e, f, g, h, i);
	}

	public Box copy() {
		return createCached(this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ);
	}

	public HitResult raycast(Vec3d min, Vec3d max) {
		Vec3d vec3d3 = min.interpolateByX(max, this.minX);
		Vec3d vec3d4 = min.interpolateByX(max, this.maxX);
		Vec3d vec3d5 = min.interpolateByY(max, this.minY);
		Vec3d vec3d6 = min.interpolateByY(max, this.maxY);
		Vec3d vec3d7 = min.interpolateByZ(max, this.minZ);
		Vec3d vec3d8 = min.interpolateByZ(max, this.maxZ);
		if (!this.containsInYZPlane(vec3d3)) {
			vec3d3 = null;
		}

		if (!this.containsInYZPlane(vec3d4)) {
			vec3d4 = null;
		}

		if (!this.containsInXZPlane(vec3d5)) {
			vec3d5 = null;
		}

		if (!this.containsInXZPlane(vec3d6)) {
			vec3d6 = null;
		}

		if (!this.containsInXYPlane(vec3d7)) {
			vec3d7 = null;
		}

		if (!this.containsInXYPlane(vec3d8)) {
			vec3d8 = null;
		}

		Object object = null;
		if (vec3d3 != null && (object == null || min.squaredDistanceTo(vec3d3) < min.squaredDistanceTo((Vec3d)object))) {
			object = vec3d3;
		}

		if (vec3d4 != null && (object == null || min.squaredDistanceTo(vec3d4) < min.squaredDistanceTo((Vec3d)object))) {
			object = vec3d4;
		}

		if (vec3d5 != null && (object == null || min.squaredDistanceTo(vec3d5) < min.squaredDistanceTo((Vec3d)object))) {
			object = vec3d5;
		}

		if (vec3d6 != null && (object == null || min.squaredDistanceTo(vec3d6) < min.squaredDistanceTo((Vec3d)object))) {
			object = vec3d6;
		}

		if (vec3d7 != null && (object == null || min.squaredDistanceTo(vec3d7) < min.squaredDistanceTo((Vec3d)object))) {
			object = vec3d7;
		}

		if (vec3d8 != null && (object == null || min.squaredDistanceTo(vec3d8) < min.squaredDistanceTo((Vec3d)object))) {
			object = vec3d8;
		}

		if (object == null) {
			return null;
		}

		int i = -1;
		if (object == vec3d3) {
			i = 4;
		}

		if (object == vec3d4) {
			i = 5;
		}

		if (object == vec3d5) {
			i = 0;
		}

		if (object == vec3d6) {
			i = 1;
		}

		if (object == vec3d7) {
			i = 2;
		}

		if (object == vec3d8) {
			i = 3;
		}

		return new HitResult(0, 0, 0, i, (Vec3d)object);
	}

	private boolean containsInYZPlane(Vec3d pos) {
		return pos == null ? false : pos.y >= this.minY && pos.y <= this.maxY && pos.z >= this.minZ && pos.z <= this.maxZ;
	}

	private boolean containsInXZPlane(Vec3d pos) {
		return pos == null ? false : pos.x >= this.minX && pos.x <= this.maxX && pos.z >= this.minZ && pos.z <= this.maxZ;
	}

	private boolean containsInXYPlane(Vec3d pos) {
		return pos == null ? false : pos.x >= this.minX && pos.x <= this.maxX && pos.y >= this.minY && pos.y <= this.maxY;
	}

	public void clone(Box other) {
		this.minX = other.minX;
		this.minY = other.minY;
		this.minZ = other.minZ;
		this.maxX = other.maxX;
		this.maxY = other.maxY;
		this.maxZ = other.maxZ;
	}

	@Override
	public String toString() {
		return "box[" + this.minX + ", " + this.minY + ", " + this.minZ + " -> " + this.maxX + ", " + this.maxY + ", " + this.maxZ + "]";
	}
}
