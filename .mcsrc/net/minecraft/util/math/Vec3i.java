package net.minecraft.util.math;

public class Vec3i implements Comparable<Vec3i> {
	public int x;
	public int y;
	public int z;

	public Vec3i() {
	}

	public Vec3i(int x, int y, int z) {
		this.x = x;
		this.y = y;
		this.z = z;
	}

	public Vec3i(Vec3i vec) {
		this.x = vec.x;
		this.y = vec.y;
		this.z = vec.z;
	}

	@Override
	public boolean equals(Object o) {
		if (!(o instanceof Vec3i)) {
			return false;
		}

		Vec3i vec3i = (Vec3i)o;
		return this.x == vec3i.x && this.y == vec3i.y && this.z == vec3i.z;
	}

	@Override
	public int hashCode() {
		return this.x + this.z << 8 + this.y << 16;
	}

	public int compareTo(Vec3i vec3i) {
		if (this.y == vec3i.y) {
			return this.z == vec3i.z ? this.x - vec3i.x : this.z - vec3i.z;
		} else {
			return this.y - vec3i.y;
		}
	}

	public double distanceTo(int x, int y, int z) {
		int i = this.x - x;
		int j = this.y - y;
		int k = this.z - z;
		return Math.sqrt(i * i + j * j + k * k);
	}
}
