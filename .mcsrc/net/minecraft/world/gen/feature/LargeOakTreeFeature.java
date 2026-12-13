package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class LargeOakTreeFeature extends Feature {
	static final byte[] MINOR_AXES = new byte[]{2, 0, 0, 1, 2, 1};
	Random random = new Random();
	World world;
	int[] origin = new int[]{0, 0, 0};
	int height = 0;
	int trunkHeight;
	double trunkScale = 0.618;
	double branchDensity = 1.0;
	double branchSlope = 0.381;
	double branchLengthScale = 1.0;
	double foliageDensity = 1.0;
	int trunkWidth = 1;
	int maxTrunkHeight = 12;
	int foliageClusterHeight = 4;
	int[][] branches;

	void makeBranches() {
		this.trunkHeight = (int)(this.height * this.trunkScale);
		if (this.trunkHeight >= this.height) {
			this.trunkHeight = this.height - 1;
		}

		int i = (int)(1.382 + Math.pow(this.foliageDensity * this.height / 13.0, 2.0));
		if (i < 1) {
			i = 1;
		}

		int[][] is = new int[i * this.height][4];
		int j = this.origin[1] + this.height - this.foliageClusterHeight;
		int k = 1;
		int l = this.origin[1] + this.trunkHeight;
		int m = j - this.origin[1];
		is[0][0] = this.origin[0];
		is[0][1] = j;
		is[0][2] = this.origin[2];
		is[0][3] = l;
		j--;

		while (m >= 0) {
			int n = 0;
			float f8 = this.getTreeShape(m);
			if (f8 < 0.0F) {
				j--;
				m--;
			} else {
				double d = 0.5;

				while (n < i) {
					double e = this.branchLengthScale * (f8 * (this.random.nextFloat() + 0.328));
					double f11 = this.random.nextFloat() * 2.0 * 3.14159;
					int o = MathHelper.floor(e * Math.sin(f11) + this.origin[0] + d);
					int p = MathHelper.floor(e * Math.cos(f11) + this.origin[2] + d);
					int[] js = new int[]{o, j, p};
					int[] ks = new int[]{o, j + this.foliageClusterHeight, p};
					if (this.tryBranch(js, ks) == -1) {
						int[] ls = new int[]{this.origin[0], this.origin[1], this.origin[2]};
						double g = Math.sqrt(Math.pow(Math.abs(this.origin[0] - js[0]), 2.0) + Math.pow(Math.abs(this.origin[2] - js[2]), 2.0));
						double h = g * this.branchSlope;
						if (js[1] - h > l) {
							ls[1] = l;
						} else {
							ls[1] = (int)(js[1] - h);
						}

						if (this.tryBranch(ls, js) == -1) {
							is[k][0] = o;
							is[k][1] = j;
							is[k][2] = p;
							is[k][3] = ls[1];
							k++;
						}
					}

					n++;
				}

				j--;
				m--;
			}
		}

		this.branches = new int[k][4];
		System.arraycopy(is, 0, this.branches, 0, k);
	}

	void placeCluster(int x, int y, int z, float shape, byte majorAxis, int clusterBlock) {
		int i = (int)(shape + 0.618);
		int j = MINOR_AXES[majorAxis];
		int k = MINOR_AXES[majorAxis + 3];
		int[] is = new int[]{x, y, z};
		int[] js = new int[]{0, 0, 0};
		int l = -i;
		int m = -i;

		for (js[majorAxis] = is[majorAxis]; l <= i; l++) {
			js[j] = is[j] + l;
			m = -i;

			while (m <= i) {
				double d = Math.sqrt(Math.pow(Math.abs(l) + 0.5, 2.0) + Math.pow(Math.abs(m) + 0.5, 2.0));
				if (d > shape) {
					m++;
				} else {
					js[k] = is[k] + m;
					int n = this.world.getBlockId(js[0], js[1], js[2]);
					if (n != 0 && n != 18) {
						m++;
					} else {
						this.world.setBlockWithoutNotifyingNeighbors(js[0], js[1], js[2], clusterBlock);
						m++;
					}
				}
			}
		}
	}

	float getTreeShape(int height) {
		if (height < this.height * 0.3) {
			return -1.618F;
		}

		float f = this.height / 2.0F;
		float g = this.height / 2.0F - height;
		float j;
		if (g == 0.0F) {
			j = f;
		} else if (Math.abs(g) >= f) {
			j = 0.0F;
		} else {
			j = (float)Math.sqrt(Math.pow(Math.abs(f), 2.0) - Math.pow(Math.abs(g), 2.0));
		}

		return j * 0.5F;
	}

	float getClusterShape(int layer) {
		if (layer < 0 || layer >= this.foliageClusterHeight) {
			return -1.0F;
		} else {
			return layer != 0 && layer != this.foliageClusterHeight - 1 ? 3.0F : 2.0F;
		}
	}

	void placeFoliageCluster(int x, int baseY, int z) {
		int i = baseY;

		for (int j = baseY + this.foliageClusterHeight; i < j; i++) {
			float f = this.getClusterShape(i - baseY);
			this.placeCluster(x, i, z, f, (byte)1, 18);
		}
	}

	void placeBranch(int[] from, int[] to, int log) {
		int[] is = new int[]{0, 0, 0};
		int i = 0;
		int j = 0;

		while (i < 3) {
			is[i] = to[i] - from[i];
			if (Math.abs(is[i]) > Math.abs(is[j])) {
				j = i;
			}

			i = (byte)(i + 1);
		}

		if (is[j] != 0) {
			int k = MINOR_AXES[j];
			int l = MINOR_AXES[j + 3];
			int n;
			if (is[j] > 0) {
				n = 1;
			} else {
				n = -1;
			}

			double d = (double)is[k] / is[j];
			double e = (double)is[l] / is[j];
			int[] js = new int[]{0, 0, 0};
			int o = 0;

			for (int p = is[j] + n; o != p; o += n) {
				js[j] = MathHelper.floor(from[j] + o + 0.5);
				js[k] = MathHelper.floor(from[k] + o * d + 0.5);
				js[l] = MathHelper.floor(from[l] + o * e + 0.5);
				this.world.setBlockWithoutNotifyingNeighbors(js[0], js[1], js[2], log);
			}
		}
	}

	void placeFoliage() {
		int i = 0;

		for (int j = this.branches.length; i < j; i++) {
			int k = this.branches[i][0];
			int l = this.branches[i][1];
			int m = this.branches[i][2];
			this.placeFoliageCluster(k, l, m);
		}
	}

	boolean shouldPlaceBranch(int height) {
		return !(height < this.height * 0.2);
	}

	void PlaceTrunk() {
		int i = this.origin[0];
		int j = this.origin[1];
		int k = this.origin[1] + this.trunkHeight;
		int l = this.origin[2];
		int[] is = new int[]{i, j, l};
		int[] js = new int[]{i, k, l};
		this.placeBranch(is, js, 17);
		if (this.trunkWidth == 2) {
			is[0]++;
			js[0]++;
			this.placeBranch(is, js, 17);
			is[2]++;
			js[2]++;
			this.placeBranch(is, js, 17);
			is[0] += -1;
			js[0] += -1;
			this.placeBranch(is, js, 17);
		}
	}

	void placeBranches() {
		int i = 0;
		int j = this.branches.length;
		int[] is = new int[]{this.origin[0], this.origin[1], this.origin[2]};

		while (i < j) {
			int[] js = this.branches[i];
			int[] ks = new int[]{js[0], js[1], js[2]};
			is[1] = js[3];
			int k = is[1] - this.origin[1];
			if (this.shouldPlaceBranch(k)) {
				this.placeBranch(is, ks, 17);
			}

			i++;
		}
	}

	int tryBranch(int[] from, int[] to) {
		int[] is = new int[]{0, 0, 0};
		int i = 0;
		int j = 0;

		while (i < 3) {
			is[i] = to[i] - from[i];
			if (Math.abs(is[i]) > Math.abs(is[j])) {
				j = i;
			}

			i = (byte)(i + 1);
		}

		if (is[j] == 0) {
			return -1;
		}

		int k = MINOR_AXES[j];
		int l = MINOR_AXES[j + 3];
		int n;
		if (is[j] > 0) {
			n = 1;
		} else {
			n = -1;
		}

		double d = (double)is[k] / is[j];
		double e = (double)is[l] / is[j];
		int[] js = new int[]{0, 0, 0};
		int o = 0;

		int p;
		for (p = is[j] + n; o != p; o += n) {
			js[j] = from[j] + o;
			js[k] = MathHelper.floor(from[k] + o * d);
			js[l] = MathHelper.floor(from[l] + o * e);
			int q = this.world.getBlockId(js[0], js[1], js[2]);
			if (q != 0 && q != 18) {
				break;
			}
		}

		return o == p ? -1 : Math.abs(o);
	}

	boolean canPlace() {
		int[] is = new int[]{this.origin[0], this.origin[1], this.origin[2]};
		int[] js = new int[]{this.origin[0], this.origin[1] + this.height - 1, this.origin[2]};
		int i = this.world.getBlockId(this.origin[0], this.origin[1] - 1, this.origin[2]);
		if (i != 2 && i != 3) {
			return false;
		}

		int j = this.tryBranch(is, js);
		if (j == -1) {
			return true;
		}

		if (j < 6) {
			return false;
		}

		this.height = j;
		return true;
	}

	@Override
	public void prepare(double d0, double d1, double d2) {
		this.maxTrunkHeight = (int)(d0 * 12.0);
		if (d0 > 0.5) {
			this.foliageClusterHeight = 5;
		}

		this.branchLengthScale = d1;
		this.foliageDensity = d2;
	}

	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		this.world = world;
		long l = random.nextLong();
		this.random.setSeed(l);
		this.origin[0] = x;
		this.origin[1] = y;
		this.origin[2] = z;
		if (this.height == 0) {
			this.height = 5 + this.random.nextInt(this.maxTrunkHeight);
		}

		if (!this.canPlace()) {
			return false;
		}

		this.makeBranches();
		this.placeFoliage();
		this.PlaceTrunk();
		this.placeBranches();
		return true;
	}
}
