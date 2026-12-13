package net.minecraft.entity.ai.pathing;

public class PathMinHeap {
	private PathNode[] pathNodes = new PathNode[1024];
	private int count = 0;

	public PathNode push(PathNode node) {
		if (node.heapIndex >= 0) {
			throw new IllegalStateException("OW KNOWS!");
		}

		if (this.count == this.pathNodes.length) {
			PathNode[] pathNodes = new PathNode[this.count << 1];
			System.arraycopy(this.pathNodes, 0, pathNodes, 0, this.count);
			this.pathNodes = pathNodes;
		}

		this.pathNodes[this.count] = node;
		node.heapIndex = this.count;
		this.shiftUp(this.count++);
		return node;
	}

	public void clear() {
		this.count = 0;
	}

	public PathNode pop() {
		PathNode pathNode = this.pathNodes[0];
		this.pathNodes[0] = this.pathNodes[--this.count];
		this.pathNodes[this.count] = null;
		if (this.count > 0) {
			this.shiftDown(0);
		}

		pathNode.heapIndex = -1;
		return pathNode;
	}

	public void setNodeWeight(PathNode node, float weight) {
		float f = node.heapWeight;
		node.heapWeight = weight;
		if (weight < f) {
			this.shiftUp(node.heapIndex);
		} else {
			this.shiftDown(node.heapIndex);
		}
	}

	private void shiftUp(int index) {
		PathNode pathNode2 = this.pathNodes[index];
		float f = pathNode2.heapWeight;

		while (index > 0) {
			int i = index - 1 >> 1;
			PathNode pathNode5 = this.pathNodes[i];
			if (!(f < pathNode5.heapWeight)) {
				break;
			}

			this.pathNodes[index] = pathNode5;
			pathNode5.heapIndex = index;
			index = i;
		}

		this.pathNodes[index] = pathNode2;
		pathNode2.heapIndex = index;
	}

	private void shiftDown(int index) {
		PathNode pathNode2 = this.pathNodes[index];
		float f = pathNode2.heapWeight;

		while (true) {
			int i4 = 1 + (index << 1);
			int j = i4 + 1;
			if (i4 >= this.count) {
				break;
			}

			PathNode pathNode6 = this.pathNodes[i4];
			float g = pathNode6.heapWeight;
			Object object;
			float i11;
			if (j >= this.count) {
				object = null;
				i11 = Float.POSITIVE_INFINITY;
			} else {
				object = this.pathNodes[j];
				i11 = ((PathNode)object).heapWeight;
			}

			if (g < i11) {
				if (!(g < f)) {
					break;
				}

				this.pathNodes[index] = pathNode6;
				pathNode6.heapIndex = index;
				index = i4;
			} else {
				if (!(i11 < f)) {
					break;
				}

				this.pathNodes[index] = (PathNode)object;
				((PathNode)object).heapIndex = index;
				index = j;
			}
		}

		this.pathNodes[index] = pathNode2;
		pathNode2.heapIndex = index;
	}

	public boolean isEmpty() {
		return this.count == 0;
	}
}
