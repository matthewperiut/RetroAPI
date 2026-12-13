package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;

public class FlowingLiquidBlock extends LiquidBlock {
	int adjacentSources = 0;
	boolean[] spread = new boolean[4];
	int[] distanceToGap = new int[4];

	protected FlowingLiquidBlock(int i, Material material) {
		super(i, material);
	}

	private void convertToSource(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z);
		world.setBlockWithoutNotifyingNeighbors(x, y, z, this.id + 1, i);
		world.setBlocksDirty(x, y, z, x, y, z);
		world.blockUpdateEvent(x, y, z);
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		int i = this.getLiquidState(world, x, y, z);
		int j = 1;
		if (this.material == Material.LAVA && !world.dimension.evaporatesWater) {
			j = 2;
		}

		int k = 1;
		if (i > 0) {
			int l = -100;
			this.adjacentSources = 0;
			l = this.getLowestDepth(world, x - 1, y, z, l);
			l = this.getLowestDepth(world, x + 1, y, z, l);
			l = this.getLowestDepth(world, x, y, z - 1, l);
			l = this.getLowestDepth(world, x, y, z + 1, l);
			int m = l + j;
			if (m >= 8 || l < 0) {
				m = -1;
			}

			if (this.getLiquidState(world, x, y + 1, z) >= 0) {
				int o = this.getLiquidState(world, x, y + 1, z);
				if (o >= 8) {
					m = o;
				} else {
					m = o + 8;
				}
			}

			if (this.adjacentSources >= 2 && this.material == Material.WATER) {
				if (world.getMaterial(x, y - 1, z).isSolid()) {
					m = 0;
				} else if (world.getMaterial(x, y - 1, z) == this.material && world.getBlockMeta(x, y, z) == 0) {
					m = 0;
				}
			}

			if (this.material == Material.LAVA && i < 8 && m < 8 && m > i && random.nextInt(4) != 0) {
				m = i;
				k = 0;
			}

			if (m != i) {
				i = m;
				if (i < 0) {
					world.setBlock(x, y, z, 0);
				} else {
					world.setBlockMeta(x, y, z, i);
					world.scheduleBlockUpdate(x, y, z, this.id, this.getTickRate());
					world.notifyNeighbors(x, y, z, this.id);
				}
			} else if (k != 0) {
				this.convertToSource(world, x, y, z);
			}
		} else {
			this.convertToSource(world, x, y, z);
		}

		if (this.canSpreadTo(world, x, y - 1, z)) {
			if (i >= 8) {
				world.setBlock(x, y - 1, z, this.id, i);
			} else {
				world.setBlock(x, y - 1, z, this.id, i + 8);
			}
		} else if (i >= 0 && (i == 0 || this.isLiquidBreaking(world, x, y - 1, z))) {
			boolean[] bls = this.getSpread(world, x, y, z);
			int n = i + j;
			if (i >= 8) {
				n = 1;
			}

			if (n >= 8) {
				return;
			}

			if (bls[0]) {
				this.spreadTo(world, x - 1, y, z, n);
			}

			if (bls[1]) {
				this.spreadTo(world, x + 1, y, z, n);
			}

			if (bls[2]) {
				this.spreadTo(world, x, y, z - 1, n);
			}

			if (bls[3]) {
				this.spreadTo(world, x, y, z + 1, n);
			}
		}
	}

	private void spreadTo(World world, int x, int y, int z, int depth) {
		if (this.canSpreadTo(world, x, y, z)) {
			int i = world.getBlockId(x, y, z);
			if (i > 0) {
				if (this.material == Material.LAVA) {
					this.fizz(world, x, y, z);
				} else {
					Block.BLOCKS[i].dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
				}
			}

			world.setBlock(x, y, z, this.id, depth);
		}
	}

	private int getDistanceToGap(World world, int x, int y, int z, int distance, int fromDirection) {
		int i = 1000;

		for (int j = 0; j < 4; j++) {
			if ((j != 0 || fromDirection != 1) && (j != 1 || fromDirection != 0) && (j != 2 || fromDirection != 3) && (j != 3 || fromDirection != 2)) {
				int k = x;
				int l = y;
				int m = z;
				if (j == 0) {
					k--;
				}

				if (j == 1) {
					k++;
				}

				if (j == 2) {
					m--;
				}

				if (j == 3) {
					m++;
				}

				if (!this.isLiquidBreaking(world, k, l, m) && (world.getMaterial(k, l, m) != this.material || world.getBlockMeta(k, l, m) != 0)) {
					if (!this.isLiquidBreaking(world, k, l - 1, m)) {
						return distance;
					}

					if (distance < 4) {
						int n = this.getDistanceToGap(world, k, l, m, distance + 1, j);
						if (n < i) {
							i = n;
						}
					}
				}
			}
		}

		return i;
	}

	private boolean[] getSpread(World world, int x, int y, int z) {
		for (int i = 0; i < 4; i++) {
			this.distanceToGap[i] = 1000;
			int j = x;
			int l = y;
			int m = z;
			if (i == 0) {
				j--;
			}

			if (i == 1) {
				j++;
			}

			if (i == 2) {
				m--;
			}

			if (i == 3) {
				m++;
			}

			if (!this.isLiquidBreaking(world, j, l, m) && (world.getMaterial(j, l, m) != this.material || world.getBlockMeta(j, l, m) != 0)) {
				if (!this.isLiquidBreaking(world, j, l - 1, m)) {
					this.distanceToGap[i] = 0;
				} else {
					this.distanceToGap[i] = this.getDistanceToGap(world, j, l, m, 1, i);
				}
			}
		}

		int var9 = this.distanceToGap[0];

		for (int k = 1; k < 4; k++) {
			if (this.distanceToGap[k] < var9) {
				var9 = this.distanceToGap[k];
			}
		}

		for (int var11 = 0; var11 < 4; var11++) {
			this.spread[var11] = this.distanceToGap[var11] == var9;
		}

		return this.spread;
	}

	private boolean isLiquidBreaking(World world, int x, int y, int z) {
		int i = world.getBlockId(x, y, z);
		if (i == Block.DOOR.id || i == Block.IRON_DOOR.id || i == Block.SIGN.id || i == Block.LADDER.id || i == Block.SUGAR_CANE.id) {
			return true;
		}

		if (i == 0) {
			return false;
		}

		Material material = Block.BLOCKS[i].material;
		return material.blocksMovement();
	}

	protected int getLowestDepth(World world, int x, int y, int z, int depth) {
		int i = this.getLiquidState(world, x, y, z);
		if (i < 0) {
			return depth;
		}

		if (i == 0) {
			this.adjacentSources++;
		}

		if (i >= 8) {
			i = 0;
		}

		return depth >= 0 && i >= depth ? depth : i;
	}

	private boolean canSpreadTo(World world, int x, int y, int z) {
		Material material = world.getMaterial(x, y, z);
		if (material == this.material) {
			return false;
		} else {
			return material == Material.LAVA ? false : !this.isLiquidBreaking(world, x, y, z);
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		super.onPlaced(world, x, y, z);
		if (world.getBlockId(x, y, z) == this.id) {
			world.scheduleBlockUpdate(x, y, z, this.id, this.getTickRate());
		}
	}
}
