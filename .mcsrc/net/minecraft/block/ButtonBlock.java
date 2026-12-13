package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class ButtonBlock extends Block {
	protected ButtonBlock(int id, int textureId) {
		super(id, textureId, Material.PISTON_BREAKABLE);
		this.setTickRandomly(true);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return null;
	}

	@Override
	public int getTickRate() {
		return 20;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z, int side) {
		if (side == 2 && world.shouldSuffocate(x, y, z + 1)) {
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
		} else {
			return world.shouldSuffocate(x, y, z - 1) ? true : world.shouldSuffocate(x, y, z + 1);
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z, int direction) {
		int i = world.getBlockMeta(x, y, z);
		int j = i & 8;
		i &= 7;
		if (direction == 2 && world.shouldSuffocate(x, y, z + 1)) {
			i = 4;
		} else if (direction == 3 && world.shouldSuffocate(x, y, z - 1)) {
			i = 3;
		} else if (direction == 4 && world.shouldSuffocate(x + 1, y, z)) {
			i = 2;
		} else if (direction == 5 && world.shouldSuffocate(x - 1, y, z)) {
			i = 1;
		} else {
			i = this.getPlacementSide(world, x, y, z);
		}

		world.setBlockMeta(x, y, z, i + j);
	}

	private int getPlacementSide(World world, int x, int y, int z) {
		if (world.shouldSuffocate(x - 1, y, z)) {
			return 1;
		} else if (world.shouldSuffocate(x + 1, y, z)) {
			return 2;
		} else if (world.shouldSuffocate(x, y, z - 1)) {
			return 3;
		} else {
			return world.shouldSuffocate(x, y, z + 1) ? 4 : 1;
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
		int i5 = blockView.getBlockMeta(x, y, z);
		int j = i5 & 7;
		int k = (i5 & 8) > 0 ? 1 : 0;
		float f = 0.375F;
		float g = 0.625F;
		float h = 0.1875F;
		float i11 = 0.125F;
		if (k != 0) {
			i11 = 0.0625F;
		}

		if (j == 1) {
			this.setBoundingBox(0.0F, f, 0.5F - h, i11, g, 0.5F + h);
		} else if (j == 2) {
			this.setBoundingBox(1.0F - i11, f, 0.5F - h, 1.0F, g, 0.5F + h);
		} else if (j == 3) {
			this.setBoundingBox(0.5F - h, f, 0.0F, 0.5F + h, g, i11);
		} else if (j == 4) {
			this.setBoundingBox(0.5F - h, f, 1.0F - i11, 0.5F + h, g, 1.0F);
		}
	}

	@Override
	public void onBlockBreakStart(World world, int x, int y, int z, PlayerEntity player) {
		this.onUse(world, x, y, z, player);
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		int i = world.getBlockMeta(x, y, z);
		int j = i & 7;
		int k = 8 - (i & 8);
		if (k == 0) {
			return true;
		}

		world.setBlockMeta(x, y, z, j + k);
		world.setBlocksDirty(x, y, z, x, y, z);
		world.playSound(x + 0.5, y + 0.5, z + 0.5, "random.click", 0.3F, 0.6F);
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

		world.scheduleBlockUpdate(x, y, z, this.id, this.getTickRate());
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
			if (j == 5 && side == 1) {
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

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (!world.isRemote) {
			int i = world.getBlockMeta(x, y, z);
			if ((i & 8) != 0) {
				world.setBlockMeta(x, y, z, i & 7);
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

				world.playSound(x + 0.5, y + 0.5, z + 0.5, "random.click", 0.3F, 0.5F);
				world.setBlocksDirty(x, y, z, x, y, z);
			}
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setupRenderBoundingBox() {
		float f = 0.1875F;
		float g = 0.125F;
		float h = 0.125F;
		this.setBoundingBox(0.5F - f, 0.5F - g, 0.5F - h, 0.5F + f, 0.5F + g, 0.5F + h);
	}
}
