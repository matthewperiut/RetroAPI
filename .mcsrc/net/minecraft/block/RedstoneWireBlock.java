package net.minecraft.block;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Facings;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class RedstoneWireBlock extends Block {
	private boolean powered = true;
	private Set<BlockPos> neighborsToUpdate = new HashSet<>();

	public RedstoneWireBlock(int id, int textureId) {
		super(id, textureId, Material.PISTON_BREAKABLE);
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.0625F, 1.0F);
	}

	@Override
	public int getTexture(int side, int meta) {
		return this.textureId;
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return null;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 5;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getColorMultiplier(BlockView blockView, int x, int y, int z) {
		return 8388608;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return world.shouldSuffocate(x, y - 1, z);
	}

	private void updatePower(World world, int x, int y, int z) {
		this.doUpdatePower(world, x, y, z, x, y, z);
		ArrayList arrayList = new ArrayList<>(this.neighborsToUpdate);
		this.neighborsToUpdate.clear();

		for (int i = 0; i < arrayList.size(); i++) {
			BlockPos blockPos = (BlockPos)arrayList.get(i);
			world.notifyNeighbors(blockPos.x, blockPos.y, blockPos.z, this.id);
		}
	}

	private void doUpdatePower(World world, int x, int y, int z, int sourceX, int sourceY, int sourceZ) {
		int i = world.getBlockMeta(x, y, z);
		int j = 0;
		this.powered = false;
		int k = world.isPowered(x, y, z);
		this.powered = true;
		if (k != 0) {
			j = 15;
		} else {
			for (int l = 0; l < 4; l++) {
				int n = x;
				int p = z;
				if (l == 0) {
					n--;
				}

				if (l == 1) {
					n++;
				}

				if (l == 2) {
					p--;
				}

				if (l == 3) {
					p++;
				}

				if (n != sourceX || y != sourceY || p != sourceZ) {
					j = this.getHighestPowerWire(world, n, y, p, j);
				}

				if (world.shouldSuffocate(n, y, p) && !world.shouldSuffocate(x, y + 1, z)) {
					if (n != sourceX || y + 1 != sourceY || p != sourceZ) {
						j = this.getHighestPowerWire(world, n, y + 1, p, j);
					}
				} else if (!world.shouldSuffocate(n, y, p) && (n != sourceX || y - 1 != sourceY || p != sourceZ)) {
					j = this.getHighestPowerWire(world, n, y - 1, p, j);
				}
			}

			if (j > 0) {
				j--;
			} else {
				j = 0;
			}
		}

		if (i != j) {
			world.pauseTicking = true;
			world.setBlockMeta(x, y, z, j);
			world.setBlocksDirty(x, y, z, x, y, z);
			world.pauseTicking = false;

			for (int m = 0; m < 4; m++) {
				int o = x;
				int q = z;
				int r = y - 1;
				if (m == 0) {
					o--;
				}

				if (m == 1) {
					o++;
				}

				if (m == 2) {
					q--;
				}

				if (m == 3) {
					q++;
				}

				if (world.shouldSuffocate(o, y, q)) {
					r += 2;
				}

				int s = 0;
				s = this.getHighestPowerWire(world, o, y, q, -1);
				j = world.getBlockMeta(x, y, z);
				if (j > 0) {
					j--;
				}

				if (s >= 0 && s != j) {
					this.doUpdatePower(world, o, y, q, x, y, z);
				}

				s = this.getHighestPowerWire(world, o, r, q, -1);
				j = world.getBlockMeta(x, y, z);
				if (j > 0) {
					j--;
				}

				if (s >= 0 && s != j) {
					this.doUpdatePower(world, o, r, q, x, y, z);
				}
			}

			if (i == 0 || j == 0) {
				this.neighborsToUpdate.add(new BlockPos(x, y, z));
				this.neighborsToUpdate.add(new BlockPos(x - 1, y, z));
				this.neighborsToUpdate.add(new BlockPos(x + 1, y, z));
				this.neighborsToUpdate.add(new BlockPos(x, y - 1, z));
				this.neighborsToUpdate.add(new BlockPos(x, y + 1, z));
				this.neighborsToUpdate.add(new BlockPos(x, y, z - 1));
				this.neighborsToUpdate.add(new BlockPos(x, y, z + 1));
			}
		}
	}

	private void updateNeighborsOfWire(World world, int x, int y, int z) {
		if (world.getBlockId(x, y, z) == this.id) {
			world.notifyNeighbors(x, y, z, this.id);
			world.notifyNeighbors(x - 1, y, z, this.id);
			world.notifyNeighbors(x + 1, y, z, this.id);
			world.notifyNeighbors(x, y, z - 1, this.id);
			world.notifyNeighbors(x, y, z + 1, this.id);
			world.notifyNeighbors(x, y - 1, z, this.id);
			world.notifyNeighbors(x, y + 1, z, this.id);
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		super.onPlaced(world, x, y, z);
		if (!world.isRemote) {
			this.updatePower(world, x, y, z);
			world.notifyNeighbors(x, y + 1, z, this.id);
			world.notifyNeighbors(x, y - 1, z, this.id);
			this.updateNeighborsOfWire(world, x - 1, y, z);
			this.updateNeighborsOfWire(world, x + 1, y, z);
			this.updateNeighborsOfWire(world, x, y, z - 1);
			this.updateNeighborsOfWire(world, x, y, z + 1);
			if (world.shouldSuffocate(x - 1, y, z)) {
				this.updateNeighborsOfWire(world, x - 1, y + 1, z);
			} else {
				this.updateNeighborsOfWire(world, x - 1, y - 1, z);
			}

			if (world.shouldSuffocate(x + 1, y, z)) {
				this.updateNeighborsOfWire(world, x + 1, y + 1, z);
			} else {
				this.updateNeighborsOfWire(world, x + 1, y - 1, z);
			}

			if (world.shouldSuffocate(x, y, z - 1)) {
				this.updateNeighborsOfWire(world, x, y + 1, z - 1);
			} else {
				this.updateNeighborsOfWire(world, x, y - 1, z - 1);
			}

			if (world.shouldSuffocate(x, y, z + 1)) {
				this.updateNeighborsOfWire(world, x, y + 1, z + 1);
			} else {
				this.updateNeighborsOfWire(world, x, y - 1, z + 1);
			}
		}
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		super.onBreak(world, x, y, z);
		if (!world.isRemote) {
			world.notifyNeighbors(x, y + 1, z, this.id);
			world.notifyNeighbors(x, y - 1, z, this.id);
			this.updatePower(world, x, y, z);
			this.updateNeighborsOfWire(world, x - 1, y, z);
			this.updateNeighborsOfWire(world, x + 1, y, z);
			this.updateNeighborsOfWire(world, x, y, z - 1);
			this.updateNeighborsOfWire(world, x, y, z + 1);
			if (world.shouldSuffocate(x - 1, y, z)) {
				this.updateNeighborsOfWire(world, x - 1, y + 1, z);
			} else {
				this.updateNeighborsOfWire(world, x - 1, y - 1, z);
			}

			if (world.shouldSuffocate(x + 1, y, z)) {
				this.updateNeighborsOfWire(world, x + 1, y + 1, z);
			} else {
				this.updateNeighborsOfWire(world, x + 1, y - 1, z);
			}

			if (world.shouldSuffocate(x, y, z - 1)) {
				this.updateNeighborsOfWire(world, x, y + 1, z - 1);
			} else {
				this.updateNeighborsOfWire(world, x, y - 1, z - 1);
			}

			if (world.shouldSuffocate(x, y, z + 1)) {
				this.updateNeighborsOfWire(world, x, y + 1, z + 1);
			} else {
				this.updateNeighborsOfWire(world, x, y - 1, z + 1);
			}
		}
	}

	private int getHighestPowerWire(World world, int x, int y, int z, int power) {
		if (world.getBlockId(x, y, z) != this.id) {
			return power;
		}

		int i = world.getBlockMeta(x, y, z);
		return i > power ? i : power;
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (!world.isRemote) {
			int i = world.getBlockMeta(x, y, z);
			int j = this.canPlaceAt(world, x, y, z);
			if (j == 0) {
				this.dropStacks(world, x, y, z, i);
				world.setBlock(x, y, z, 0);
			} else {
				this.updatePower(world, x, y, z);
			}

			super.neighborUpdate(world, x, y, z, id);
		}
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Item.REDSTONE.id;
	}

	@Override
	public boolean isStrongPoweringSide(World world, int x, int y, int z, int side) {
		return !this.powered ? false : this.isPoweringSide(world, x, y, z, side);
	}

	@Override
	public boolean isPoweringSide(BlockView blockView, int x, int y, int z, int side) {
		if (!this.powered) {
			return false;
		}

		if (blockView.getBlockMeta(x, y, z) == 0) {
			return false;
		}

		if (side == 1) {
			return true;
		}

		int i = !shouldConnectTo(blockView, x - 1, y, z, 1) && (blockView.shouldSuffocate(x - 1, y, z) || !shouldConnectTo(blockView, x - 1, y - 1, z, -1)) ? 0 : 1;
		int j = !shouldConnectTo(blockView, x + 1, y, z, 3) && (blockView.shouldSuffocate(x + 1, y, z) || !shouldConnectTo(blockView, x + 1, y - 1, z, -1)) ? 0 : 1;
		int k = !shouldConnectTo(blockView, x, y, z - 1, 2) && (blockView.shouldSuffocate(x, y, z - 1) || !shouldConnectTo(blockView, x, y - 1, z - 1, -1)) ? 0 : 1;
		int l = !shouldConnectTo(blockView, x, y, z + 1, 0) && (blockView.shouldSuffocate(x, y, z + 1) || !shouldConnectTo(blockView, x, y - 1, z + 1, -1)) ? 0 : 1;
		if (!blockView.shouldSuffocate(x, y + 1, z)) {
			if (blockView.shouldSuffocate(x - 1, y, z) && shouldConnectTo(blockView, x - 1, y + 1, z, -1)) {
				i = 1;
			}

			if (blockView.shouldSuffocate(x + 1, y, z) && shouldConnectTo(blockView, x + 1, y + 1, z, -1)) {
				j = 1;
			}

			if (blockView.shouldSuffocate(x, y, z - 1) && shouldConnectTo(blockView, x, y + 1, z - 1, -1)) {
				k = 1;
			}

			if (blockView.shouldSuffocate(x, y, z + 1) && shouldConnectTo(blockView, x, y + 1, z + 1, -1)) {
				l = 1;
			}
		}

		if (k == 0 && j == 0 && i == 0 && l == 0 && side >= 2 && side <= 5) {
			return true;
		} else if (side == 2 && k != 0 && i == 0 && j == 0) {
			return true;
		} else if (side == 3 && l != 0 && i == 0 && j == 0) {
			return true;
		} else {
			return side == 4 && i != 0 && k == 0 && l == 0 ? true : side == 5 && j != 0 && k == 0 && l == 0;
		}
	}

	@Override
	public boolean canEmitRedstonePower() {
		return this.powered;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void randomDisplayTick(World world, int x, int y, int z, Random random) {
		int i6 = world.getBlockMeta(x, y, z);
		if (i6 > 0) {
			double d = x + 0.5 + (random.nextFloat() - 0.5) * 0.2;
			double e = y + 0.0625F;
			double f9 = z + 0.5 + (random.nextFloat() - 0.5) * 0.2;
			float f10 = i6 / 15.0F;
			float g = f10 * 0.6F + 0.4F;
			if (i6 == 0) {
				g = 0.0F;
			}

			float h = f10 * f10 * 0.7F - 0.5F;
			float i13 = f10 * f10 * 0.6F - 0.7F;
			if (h < 0.0F) {
				h = 0.0F;
			}

			if (i13 < 0.0F) {
				i13 = 0.0F;
			}

			world.addParticle("reddust", d, e, f9, g, h, i13);
		}
	}

	public static boolean shouldConnectTo(BlockView blockView, int x, int y, int z, int i) {
		int i5 = blockView.getBlockId(x, y, z);
		if (i5 == Block.REDSTONE_WIRE.id) {
			return true;
		}

		if (i5 == 0) {
			return false;
		}

		if (Block.BLOCKS[i5].canEmitRedstonePower()) {
			return true;
		}

		if (i5 != Block.REPEATER.id && i5 != Block.POWERED_REPEATER.id) {
			return false;
		}

		int j = blockView.getBlockMeta(x, y, z);
		return i == Facings.OPPOSITE[j & 3];
	}
}
