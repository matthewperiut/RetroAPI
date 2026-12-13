package net.minecraft.entity.ai.pathing;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

public class Path {
	private final PathNode[] nodes;
	public final int length;
	private int currentNodeIndex;

	public Path(PathNode[] nodes) {
		this.nodes = nodes;
		this.length = nodes.length;
	}

	public void next() {
		this.currentNodeIndex++;
	}

	public boolean isFinished() {
		return this.currentNodeIndex >= this.nodes.length;
	}

	public PathNode getEnd() {
		return this.length > 0 ? this.nodes[this.length - 1] : null;
	}

	public Vec3d getNodePosition(Entity entity) {
		double d = this.nodes[this.currentNodeIndex].x + (int)(entity.width + 1.0F) * 0.5;
		double e = this.nodes[this.currentNodeIndex].y;
		double f = this.nodes[this.currentNodeIndex].z + (int)(entity.width + 1.0F) * 0.5;
		return Vec3d.createCached(d, e, f);
	}
}
