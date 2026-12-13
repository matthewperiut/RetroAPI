package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class RepeaterBlock extends Block {
	public static final double[] RENDER_OFFSET = new double[]{-0.0625, 0.0625, 0.1875, 0.3125};
	private static final int[] DELAY = new int[]{1, 2, 3, 4};
	private final boolean lit;

	protected RepeaterBlock(int id, boolean lit) {
		super(id, 6, Material.PISTON_BREAKABLE);
		this.lit = (boolean)lit;
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.125F, 1.0F);
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return !world.shouldSuffocate(x, y - 1, z) ? false : super.canPlaceAt(world, x, y, z);
	}

	@Override
	public boolean canGrow(World world, int x, int y, int z) {
		return !world.shouldSuffocate(x, y - 1, z) ? false : super.canGrow(world, x, y, z);
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		int i = world.getBlockMeta(x, y, z);
		int j = this.isPowered(world, x, y, z, i);
		if (this.lit && j == 0) {
			world.setBlock(x, y, z, Block.REPEATER.id, i);
		} else if (!this.lit) {
			world.setBlock(x, y, z, Block.POWERED_REPEATER.id, i);
			if (j == 0) {
				int k = (i & 12) >> 2;
				world.scheduleBlockUpdate(x, y, z, Block.POWERED_REPEATER.id, DELAY[k] * 2);
			}
		}
	}

	@Override
	public int getTexture(int side, int meta) {
		if (side == 0) {
			return this.lit ? 99 : 115;
		} else if (side == 1) {
			return this.lit ? 147 : 131;
		} else {
			return 5;
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isSideVisible(BlockView blockView, int x, int y, int z, int side) {
		return side != 0 && side != 1;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 15;
	}

	@Override
	public int getTexture(int side) {
		return this.getTexture(side, 0);
	}

	@Override
	public boolean isStrongPoweringSide(World world, int x, int y, int z, int side) {
		return this.isPoweringSide(world, x, y, z, side);
	}

	@Override
	public boolean isPoweringSide(BlockView blockView, int x, int y, int z, int side) {
		if (!this.lit) {
			return false;
		} else {
			int i = blockView.getBlockMeta(x, y, z) & 3;
			if (i == 0 && side == 3) {
				return true;
			} else if (i == 1 && side == 4) {
				return true;
			} else {
				return i == 2 && side == 2 ? true : i == 3 && side == 5;
			}
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (!this.canGrow(world, x, y, z)) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
		} else {
			int i = world.getBlockMeta(x, y, z);
			int j = this.isPowered(world, x, y, z, i);
			int k = (i & 12) >> 2;
			if (this.lit && j == 0) {
				world.scheduleBlockUpdate(x, y, z, this.id, DELAY[k] * 2);
			} else if (!this.lit && j != 0) {
				world.scheduleBlockUpdate(x, y, z, this.id, DELAY[k] * 2);
			}
		}
	}

	private boolean isPowered(World world, int x, int y, int z, int meta) {
		int i = meta & 3;
		switch (i) {
			case 0:
				return world.isPoweringSide(x, y, z + 1, 3) || world.getBlockId(x, y, z + 1) == Block.REDSTONE_WIRE.id && world.getBlockMeta(x, y, z + 1) > 0;
			case 1:
				return world.isPoweringSide(x - 1, y, z, 4) || world.getBlockId(x - 1, y, z) == Block.REDSTONE_WIRE.id && world.getBlockMeta(x - 1, y, z) > 0;
			case 2:
				return world.isPoweringSide(x, y, z - 1, 2) || world.getBlockId(x, y, z - 1) == Block.REDSTONE_WIRE.id && world.getBlockMeta(x, y, z - 1) > 0;
			case 3:
				return world.isPoweringSide(x + 1, y, z, 5) || world.getBlockId(x + 1, y, z) == Block.REDSTONE_WIRE.id && world.getBlockMeta(x + 1, y, z) > 0;
			default:
				return false;
		}
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		int i = world.getBlockMeta(x, y, z);
		int j = (i & 12) >> 2;
		j = j + 1 << 2 & 12;
		world.setBlockMeta(x, y, z, j | i & 3);
		return true;
	}

	@Override
	public boolean canEmitRedstonePower() {
		return false;
	}

	@Override
	public void onPlaced(World world, int x, int y, int z, LivingEntity placer) {
		int i = ((MathHelper.floor(placer.yaw * 4.0F / 360.0F + 0.5) & 3) + 2) % 4;
		world.setBlockMeta(x, y, z, i);
		int j = this.isPowered(world, x, y, z, i);
		if (j != 0) {
			world.scheduleBlockUpdate(x, y, z, this.id, 1);
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		world.notifyNeighbors(x + 1, y, z, this.id);
		world.notifyNeighbors(x - 1, y, z, this.id);
		world.notifyNeighbors(x, y, z + 1, this.id);
		world.notifyNeighbors(x, y, z - 1, this.id);
		world.notifyNeighbors(x, y - 1, z, this.id);
		world.notifyNeighbors(x, y + 1, z, this.id);
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Item.REPEATER.id;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void randomDisplayTick(World world, int x, int y, int z, Random random) {
		if (this.lit) {
			int i = world.getBlockMeta(x, y, z);
			double d = x + 0.5F + (random.nextFloat() - 0.5F) * 0.2;
			double e = y + 0.4F + (random.nextFloat() - 0.5F) * 0.2;
			double f = z + 0.5F + (random.nextFloat() - 0.5F) * 0.2;
			double g = 0.0;
			double h = 0.0;
			if (random.nextInt(2) == 0) {
				switch (i & 3) {
					case 0:
						h = -0.3125;
						break;
					case 1:
						g = 0.3125;
						break;
					case 2:
						h = 0.3125;
						break;
					case 3:
						g = -0.3125;
				}
			} else {
				int j = (i & 12) >> 2;
				switch (i & 3) {
					case 0:
						h = RENDER_OFFSET[j];
						break;
					case 1:
						g = -RENDER_OFFSET[j];
						break;
					case 2:
						h = -RENDER_OFFSET[j];
						break;
					case 3:
						g = RENDER_OFFSET[j];
				}
			}

			world.addParticle("reddust", d + g, e, f + h, 0.0, 0.0, 0.0);
		}
	}
}
