package net.minecraft.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class RedstoneTorchBlock extends TorchBlock {
	private boolean lit = false;
	private static List<RedstoneTorchBurnoutEntry> burnoutEntries = new ArrayList<>();

	@Override
	public int getTexture(int side, int meta) {
		return side == 1 ? Block.REDSTONE_WIRE.getTexture(side, meta) : super.getTexture(side, meta);
	}

	private boolean isBurnedOut(World world, int x, int y, int z, boolean addNew) {
		if (addNew) {
			burnoutEntries.add(new RedstoneTorchBurnoutEntry(x, y, z, world.getTime()));
		}

		int i = 0;

		for (int j = 0; j < burnoutEntries.size(); j++) {
			RedstoneTorchBurnoutEntry redstoneTorchBurnoutEntry = burnoutEntries.get(j);
			if (redstoneTorchBurnoutEntry.x == x && redstoneTorchBurnoutEntry.y == y && redstoneTorchBurnoutEntry.z == z) {
				if (++i >= 8) {
					return true;
				}
			}
		}

		return false;
	}

	protected RedstoneTorchBlock(int id, int textureId, boolean lit) {
		super(id, textureId);
		this.lit = (boolean)lit;
		this.setTickRandomly(true);
	}

	@Override
	public int getTickRate() {
		return 2;
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		if (world.getBlockMeta(x, y, z) == 0) {
			super.onPlaced(world, x, y, z);
		}

		if (this.lit) {
			world.notifyNeighbors(x, y - 1, z, this.id);
			world.notifyNeighbors(x, y + 1, z, this.id);
			world.notifyNeighbors(x - 1, y, z, this.id);
			world.notifyNeighbors(x + 1, y, z, this.id);
			world.notifyNeighbors(x, y, z - 1, this.id);
			world.notifyNeighbors(x, y, z + 1, this.id);
		}
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		if (this.lit) {
			world.notifyNeighbors(x, y - 1, z, this.id);
			world.notifyNeighbors(x, y + 1, z, this.id);
			world.notifyNeighbors(x - 1, y, z, this.id);
			world.notifyNeighbors(x + 1, y, z, this.id);
			world.notifyNeighbors(x, y, z - 1, this.id);
			world.notifyNeighbors(x, y, z + 1, this.id);
		}
	}

	@Override
	public boolean isPoweringSide(BlockView blockView, int x, int y, int z, int side) {
		if (!this.lit) {
			return false;
		} else {
			int i = blockView.getBlockMeta(x, y, z);
			if (i == 5 && side == 1) {
				return false;
			} else if (i == 3 && side == 3) {
				return false;
			} else if (i == 4 && side == 2) {
				return false;
			} else {
				return i == 1 && side == 5 ? false : i != 2 || side != 4;
			}
		}
	}

	private boolean shouldUnpower(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z);
		if (i == 5 && world.isPoweringSide(x, y - 1, z, 0)) {
			return true;
		} else if (i == 3 && world.isPoweringSide(x, y, z - 1, 2)) {
			return true;
		} else if (i == 4 && world.isPoweringSide(x, y, z + 1, 3)) {
			return true;
		} else {
			return i == 1 && world.isPoweringSide(x - 1, y, z, 4) ? true : i == 2 && world.isPoweringSide(x + 1, y, z, 5);
		}
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		int i = this.shouldUnpower(world, x, y, z);

		while (burnoutEntries.size() > 0 && world.getTime() - burnoutEntries.get(0).time > 100L) {
			burnoutEntries.remove(0);
		}

		if (this.lit) {
			if (i != 0) {
				world.setBlock(x, y, z, Block.REDSTONE_TORCH.id, world.getBlockMeta(x, y, z));
				if (this.isBurnedOut(world, x, y, z, true)) {
					world.playSound(x + 0.5F, y + 0.5F, z + 0.5F, "random.fizz", 0.5F, 2.6F + (world.random.nextFloat() - world.random.nextFloat()) * 0.8F);

					for (int j = 0; j < 5; j++) {
						double d = x + random.nextDouble() * 0.6 + 0.2;
						double e = y + random.nextDouble() * 0.6 + 0.2;
						double f = z + random.nextDouble() * 0.6 + 0.2;
						world.addParticle("smoke", d, e, f, 0.0, 0.0, 0.0);
					}
				}
			}
		} else if (i == 0 && !this.isBurnedOut(world, x, y, z, false)) {
			world.setBlock(x, y, z, Block.LIT_REDSTONE_TORCH.id, world.getBlockMeta(x, y, z));
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		super.neighborUpdate(world, x, y, z, id);
		world.scheduleBlockUpdate(x, y, z, this.id, this.getTickRate());
	}

	@Override
	public boolean isStrongPoweringSide(World world, int x, int y, int z, int side) {
		return side == 0 ? this.isPoweringSide(world, x, y, z, side) : false;
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Block.LIT_REDSTONE_TORCH.id;
	}

	@Override
	public boolean canEmitRedstonePower() {
		return true;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void randomDisplayTick(World world, int x, int y, int z, Random random) {
		if (this.lit) {
			int i = world.getBlockMeta(x, y, z);
			double d = x + 0.5F + (random.nextFloat() - 0.5F) * 0.2;
			double e = y + 0.7F + (random.nextFloat() - 0.5F) * 0.2;
			double f = z + 0.5F + (random.nextFloat() - 0.5F) * 0.2;
			double g = 0.22F;
			double h = 0.27F;
			if (i == 1) {
				world.addParticle("reddust", d - h, e + g, f, 0.0, 0.0, 0.0);
			} else if (i == 2) {
				world.addParticle("reddust", d + h, e + g, f, 0.0, 0.0, 0.0);
			} else if (i == 3) {
				world.addParticle("reddust", d, e + g, f - h, 0.0, 0.0, 0.0);
			} else if (i == 4) {
				world.addParticle("reddust", d, e + g, f + h, 0.0, 0.0, 0.0);
			} else {
				world.addParticle("reddust", d, e, f, 0.0, 0.0, 0.0);
			}
		}
	}
}
