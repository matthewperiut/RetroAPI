package net.minecraft.block;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class LeverBlock extends Block {
	protected LeverBlock(int id, int textureId) {
		super(id, textureId, Material.PISTON_BREAKABLE);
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
		return 12;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z, int side) {
		if (side == 1 && world.shouldSuffocate(x, y - 1, z)) {
			return true;
		} else if (side == 2 && world.shouldSuffocate(x, y, z + 1)) {
			return true;
		} else if (side == 3 && world.shouldSuffocate(x, y, z - 1)) {
			return true;
		} else {
			return side == 4 && world.shouldSuffocate(x + 1, y, z) ? true : side == 5 && world.shouldSuffocate(x - 1, y, z);
		}
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		if (world.shouldSuffocate(x - 1, y, z)) {
			return true;
		} else if (world.shouldSuffocate(x + 1, y, z)) {
			return true;
		} else if (world.shouldSuffocate(x, y, z - 1)) {
			return true;
		} else {
			return world.shouldSuffocate(x, y, z + 1) ? true : world.shouldSuffocate(x, y - 1, z);
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z, int direction) {
		int i = world.getBlockMeta(x, y, z);
		int j = i & 8;
		i &= 7;
		i = -1;
		if (direction == 1 && world.shouldSuffocate(x, y - 1, z)) {
			i = 5 + world.random.nextInt(2);
		}

		if (direction == 2 && world.shouldSuffocate(x, y, z + 1)) {
			i = 4;
		}

		if (direction == 3 && world.shouldSuffocate(x, y, z - 1)) {
			i = 3;
		}

		if (direction == 4 && world.shouldSuffocate(x + 1, y, z)) {
			i = 2;
		}

		if (direction == 5 && world.shouldSuffocate(x - 1, y, z)) {
			i = 1;
		}

		if (i == -1) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
		} else {
			world.setBlockMeta(x, y, z, i + j);
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (this.breakIfCannotPlaceAt(world, x, y, z)) {
			int i = world.getBlockMeta(x, y, z) & 7;
			int j = 0;
			if (!world.shouldSuffocate(x - 1, y, z) && i == 1) {
				j = 1;
			}

			if (!world.shouldSuffocate(x + 1, y, z) && i == 2) {
				j = 1;
			}

			if (!world.shouldSuffocate(x, y, z - 1) && i == 3) {
				j = 1;
			}

			if (!world.shouldSuffocate(x, y, z + 1) && i == 4) {
				j = 1;
			}

			if (!world.shouldSuffocate(x, y - 1, z) && i == 5) {
				j = 1;
			}

			if (!world.shouldSuffocate(x, y - 1, z) && i == 6) {
				j = 1;
			}

			if (j != 0) {
				this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
				world.setBlock(x, y, z, 0);
			}
		}
	}

	private boolean breakIfCannotPlaceAt(World world, int x, int y, int z) {
		if (!this.canPlaceAt(world, x, y, z)) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
			return false;
		} else {
			return true;
		}
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		int i = blockView.getBlockMeta(x, y, z) & 7;
		float f = 0.1875F;
		if (i == 1) {
			this.setBoundingBox(0.0F, 0.2F, 0.5F - f, f * 2.0F, 0.8F, 0.5F + f);
		} else if (i == 2) {
			this.setBoundingBox(1.0F - f * 2.0F, 0.2F, 0.5F - f, 1.0F, 0.8F, 0.5F + f);
		} else if (i == 3) {
			this.setBoundingBox(0.5F - f, 0.2F, 0.0F, 0.5F + f, 0.8F, f * 2.0F);
		} else if (i == 4) {
			this.setBoundingBox(0.5F - f, 0.2F, 1.0F - f * 2.0F, 0.5F + f, 0.8F, 1.0F);
		} else {
			f = 0.25F;
			this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, 0.6F, 0.5F + f);
		}
	}

	@Override
	public void onBlockBreakStart(World world, int x, int y, int z, PlayerEntity player) {
		this.onUse(world, x, y, z, player);
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		if (world.isRemote) {
			return true;
		}

		int i = world.getBlockMeta(x, y, z);
		int j = i & 7;
		int k = 8 - (i & 8);
		world.setBlockMeta(x, y, z, j + k);
		world.setBlocksDirty(x, y, z, x, y, z);
		world.playSound(x + 0.5, y + 0.5, z + 0.5, "random.click", 0.3F, k > 0 ? 0.6F : 0.5F);
		world.notifyNeighbors(x, y, z, this.id);
		if (j == 1) {
			world.notifyNeighbors(x - 1, y, z, this.id);
		} else if (j == 2) {
			world.notifyNeighbors(x + 1, y, z, this.id);
		} else if (j == 3) {
			world.notifyNeighbors(x, y, z - 1, this.id);
		} else if (j == 4) {
			world.notifyNeighbors(x, y, z + 1, this.id);
		} else {
			world.notifyNeighbors(x, y - 1, z, this.id);
		}

		return true;
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z);
		if ((i & 8) > 0) {
			world.notifyNeighbors(x, y, z, this.id);
			int j = i & 7;
			if (j == 1) {
				world.notifyNeighbors(x - 1, y, z, this.id);
			} else if (j == 2) {
				world.notifyNeighbors(x + 1, y, z, this.id);
			} else if (j == 3) {
				world.notifyNeighbors(x, y, z - 1, this.id);
			} else if (j == 4) {
				world.notifyNeighbors(x, y, z + 1, this.id);
			} else {
				world.notifyNeighbors(x, y - 1, z, this.id);
			}
		}

		super.onBreak(world, x, y, z);
	}

	@Override
	public boolean isPoweringSide(BlockView blockView, int x, int y, int z, int side) {
		return (blockView.getBlockMeta(x, y, z) & 8) > 0;
	}

	@Override
	public boolean isStrongPoweringSide(World world, int x, int y, int z, int side) {
		int i = world.getBlockMeta(x, y, z);
		if ((i & 8) == 0) {
			return false;
		} else {
			int j = i & 7;
			if (j == 6 && side == 1) {
				return true;
			} else if (j == 5 && side == 1) {
				return true;
			} else if (j == 4 && side == 2) {
				return true;
			} else if (j == 3 && side == 3) {
				return true;
			} else {
				return j == 2 && side == 4 ? true : j == 1 && side == 5;
			}
		}
	}

	@Override
	public boolean canEmitRedstonePower() {
		return true;
	}
}
