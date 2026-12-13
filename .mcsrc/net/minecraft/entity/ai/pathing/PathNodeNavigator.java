package net.minecraft.entity.ai.pathing;

import net.minecraft.block.Block;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.IntHashMap;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;

public class PathNodeNavigator {
	private BlockView blockView;
	private PathMinHeap minHeap = new PathMinHeap();
	private IntHashMap<PathNode> pathNodeCache = new IntHashMap<>();
	private PathNode[] successors = new PathNode[32];

	public PathNodeNavigator(BlockView blockView) {
		this.blockView = blockView;
	}

	public Path findPath(Entity startEntity, Entity endEntity, float distance) {
		return this.findPath(startEntity, endEntity.x, endEntity.boundingBox.minY, endEntity.z, distance);
	}

	public Path findPath(Entity startEntity, int x, int y, int z, float distance) {
		return this.findPath(startEntity, x + 0.5F, y + 0.5F, z + 0.5F, distance);
	}

	private Path findPath(Entity startEntity, double x, double y, double z, float distance) {
		this.minHeap.clear();
		this.pathNodeCache.clear();
		PathNode pathNode6 = this.getNode(
			MathHelper.floor(startEntity.boundingBox.minX), MathHelper.floor(startEntity.boundingBox.minY), MathHelper.floor(startEntity.boundingBox.minZ)
		);
		PathNode pathNode7 = this.getNode(MathHelper.floor(x - startEntity.width / 2.0F), MathHelper.floor(y), MathHelper.floor(z - startEntity.width / 2.0F));
		PathNode pathNode8 = new PathNode(
			MathHelper.floor(startEntity.width + 1.0F), MathHelper.floor(startEntity.height + 1.0F), MathHelper.floor(startEntity.width + 1.0F)
		);
		return this.findPath(startEntity, pathNode6, pathNode7, pathNode8, distance);
	}

	private Path findPath(Entity startEntity, PathNode startNode, PathNode endNode, PathNode position, float distance) {
		startNode.penalizedPathLength = 0.0F;
		startNode.distanceToNearestTarget = startNode.getDistance(endNode);
		startNode.heapWeight = startNode.distanceToNearestTarget;
		this.minHeap.clear();
		this.minHeap.push(startNode);
		PathNode pathNode6 = startNode;

		while (!this.minHeap.isEmpty()) {
			PathNode pathNode7 = this.minHeap.pop();
			if (pathNode7.equals(endNode)) {
				return this.createPath(startNode, endNode);
			}

			if (pathNode7.getDistance(endNode) < pathNode6.getDistance(endNode)) {
				pathNode6 = pathNode7;
			}

			pathNode7.visited = true;
			int i = this.getSuccessors(startEntity, pathNode7, position, endNode, distance);

			for (int j = 0; j < i; j++) {
				PathNode pathNode10 = this.successors[j];
				float f = pathNode7.penalizedPathLength + pathNode7.getDistance(pathNode10);
				if (!pathNode10.isInHeap() || f < pathNode10.penalizedPathLength) {
					pathNode10.previous = pathNode7;
					pathNode10.penalizedPathLength = f;
					pathNode10.distanceToNearestTarget = pathNode10.getDistance(endNode);
					if (pathNode10.isInHeap()) {
						this.minHeap.setNodeWeight(pathNode10, pathNode10.penalizedPathLength + pathNode10.distanceToNearestTarget);
					} else {
						pathNode10.heapWeight = pathNode10.penalizedPathLength + pathNode10.distanceToNearestTarget;
						this.minHeap.push(pathNode10);
					}
				}
			}
		}

		return pathNode6 == startNode ? null : this.createPath(startNode, pathNode6);
	}

	private int getSuccessors(Entity startEntity, PathNode startNode, PathNode endNode, PathNode position, float distance) {
		int i = 0;
		int j = 0;
		if (this.isPassable(startEntity, startNode.x, startNode.y + 1, startNode.z, endNode) == 1) {
			j = 1;
		}

		PathNode pathNode8 = this.getNode(startEntity, startNode.x, startNode.y, startNode.z + 1, endNode, j);
		PathNode pathNode9 = this.getNode(startEntity, startNode.x - 1, startNode.y, startNode.z, endNode, j);
		PathNode pathNode10 = this.getNode(startEntity, startNode.x + 1, startNode.y, startNode.z, endNode, j);
		PathNode pathNode11 = this.getNode(startEntity, startNode.x, startNode.y, startNode.z - 1, endNode, j);
		if (pathNode8 != null && !pathNode8.visited && pathNode8.getDistance(position) < distance) {
			this.successors[i++] = pathNode8;
		}

		if (pathNode9 != null && !pathNode9.visited && pathNode9.getDistance(position) < distance) {
			this.successors[i++] = pathNode9;
		}

		if (pathNode10 != null && !pathNode10.visited && pathNode10.getDistance(position) < distance) {
			this.successors[i++] = pathNode10;
		}

		if (pathNode11 != null && !pathNode11.visited && pathNode11.getDistance(position) < distance) {
			this.successors[i++] = pathNode11;
		}

		return i;
	}

	private PathNode getNode(Entity entity, int x, int y, int z, PathNode endNode, int stepHeight) {
		Object object = null;
		if (this.isPassable(entity, x, y, z, endNode) == 1) {
			object = this.getNode(x, y, z);
		}

		if (object == null && stepHeight > 0 && this.isPassable(entity, x, y + stepHeight, z, endNode) == 1) {
			object = this.getNode(x, y + stepHeight, z);
			y += stepHeight;
		}

		if (object != null) {
			int i = 0;
			int j = 0;

			while (y > 0 && (j = this.isPassable(entity, x, y - 1, z, endNode)) == 1) {
				if (++i >= 4) {
					return null;
				}

				if (--y > 0) {
					object = this.getNode(x, y, z);
				}
			}

			if (j == -2) {
				return null;
			}
		}

		return (PathNode)object;
	}

	private final PathNode getNode(int x, int y, int z) {
		int i = PathNode.hash(x, y, z);
		PathNode pathNode = this.pathNodeCache.get(i);
		if (pathNode == null) {
			pathNode = new PathNode(x, y, z);
			this.pathNodeCache.put(i, pathNode);
		}

		return pathNode;
	}

	private int isPassable(Entity entity, int x, int y, int z, PathNode node) {
		for (int i = x; i < x + node.x; i++) {
			for (int j = y; j < y + node.y; j++) {
				for (int k = z; k < z + node.z; k++) {
					int l = this.blockView.getBlockId(i, j, k);
					if (l > 0) {
						if (l != Block.IRON_DOOR.id && l != Block.DOOR.id) {
							Material material = Block.BLOCKS[l].material;
							if (material.blocksMovement()) {
								return 0;
							}

							if (material == Material.WATER) {
								return -1;
							}

							if (material == Material.LAVA) {
								return -2;
							}
						} else {
							int m = this.blockView.getBlockMeta(i, j, k);
							if (!DoorBlock.getOpen(m)) {
								return 0;
							}
						}
					}
				}
			}
		}

		return 1;
	}

	private Path createPath(PathNode unused, PathNode startNode) {
		int i = 1;

		for (PathNode pathNode = startNode; pathNode.previous != null; pathNode = pathNode.previous) {
			i++;
		}

		PathNode[] pathNodes = new PathNode[i];
		PathNode var7 = startNode;

		for (pathNodes[--i] = var7; var7.previous != null; pathNodes[--i] = var7) {
			var7 = var7.previous;
		}

		return new Path(pathNodes);
	}
}
