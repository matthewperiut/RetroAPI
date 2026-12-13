package net.minecraft.block;

import java.util.List;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.MinecartEntity;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class DetectorRailBlock extends RailBlock {
	public DetectorRailBlock(int id, int textureId) {
		super(id, textureId, true);
		this.setTickRandomly(true);
	}

	@Override
	public int getTickRate() {
		return 20;
	}

	@Override
	public boolean canEmitRedstonePower() {
		return true;
	}

	@Override
	public void onEntityCollision(World world, int x, int y, int z, Entity entity) {
		if (!world.isRemote) {
			int i = world.getBlockMeta(x, y, z);
			if ((i & 8) == 0) {
				this.updatePoweredStatus(world, x, y, z, i);
			}
		}
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (!world.isRemote) {
			int i = world.getBlockMeta(x, y, z);
			if ((i & 8) != 0) {
				this.updatePoweredStatus(world, x, y, z, i);
			}
		}
	}

	@Override
	public boolean isPoweringSide(BlockView blockView, int x, int y, int z, int side) {
		return (blockView.getBlockMeta(x, y, z) & 8) != 0;
	}

	@Override
	public boolean isStrongPoweringSide(World world, int x, int y, int z, int side) {
		return (world.getBlockMeta(x, y, z) & 8) == 0 ? false : side == 1;
	}

	private void updatePoweredStatus(World world, int x, int y, int z, int meta) {
		int i = (meta & 8) != 0 ? 1 : 0;
		int j = 0;
		float f = 0.125F;
		List list = world.collectEntitiesByClass(MinecartEntity.class, Box.createCached(x + f, y, z + f, x + 1 - f, y + 0.25, z + 1 - f));
		if (list.size() > 0) {
			j = 1;
		}

		if (j != 0 && i == 0) {
			world.setBlockMeta(x, y, z, meta | 8);
			world.notifyNeighbors(x, y, z, this.id);
			world.notifyNeighbors(x, y - 1, z, this.id);
			world.setBlocksDirty(x, y, z, x, y, z);
		}

		if (j == 0 && i != 0) {
			world.setBlockMeta(x, y, z, meta & 7);
			world.notifyNeighbors(x, y, z, this.id);
			world.notifyNeighbors(x, y - 1, z, this.id);
			world.setBlocksDirty(x, y, z, x, y, z);
		}

		if (j != 0) {
			world.scheduleBlockUpdate(x, y, z, this.id, this.getTickRate());
		}
	}
}
