package net.minecraft.entity.ai.pathing;

import net.minecraft.util.math.MathHelper;

public class PathNode {
	public final int x;
	public final int y;
	public final int z;
	private final int hashCode;
	int heapIndex = -1;
	float penalizedPathLength;
	float distanceToNearestTarget;
	float heapWeight;
	PathNode previous;
	public boolean visited = false;

	public PathNode(int x, int y, int z) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.hashCode = hash(x, y, z);
	}

	public static int hash(int x, int y, int z) {
		return y & 0xFF | (x & 32767) << 8 | (z & 32767) << 24 | (x < 0 ? Integer.MIN_VALUE : 0) | (z < 0 ? 32768 : 0);
	}

	public float getDistance(PathNode node) {
		float f = node.x - this.x;
		float g = node.y - this.y;
		float h = node.z - this.z;
		return MathHelper.sqrt(f * f + g * g + h * h);
	}

	@Override
	public boolean equals(Object object) {
		if (!(object instanceof PathNode)) {
			return false;
		}

		PathNode pathNode = (PathNode)object;
		return this.hashCode == pathNode.hashCode && this.x == pathNode.x && this.y == pathNode.y && this.z == pathNode.z;
	}

	@Override
	public int hashCode() {
		return this.hashCode;
	}

	public boolean isInHeap() {
		return this.heapIndex >= 0;
	}

	@Override
	public String toString() {
		return this.x + ", " + this.y + ", " + this.z;
	}
}
