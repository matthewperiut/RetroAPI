package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.world.World;

public class SandBlock extends Block {
	public static boolean fallInstantly = false;

	public SandBlock(int id, int textureId) {
		super(id, textureId, Material.SAND);
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		world.scheduleBlockUpdate(x, y, z, this.id, this.getTickRate());
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		world.scheduleBlockUpdate(x, y, z, this.id, this.getTickRate());
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		this.processFall(world, x, y, z);
	}

	private void processFall(World world, int x, int y, int z) {
		int i = x;
		int j = y;
		int k = z;
		if (canFallThrough(world, i, j - 1, k) && j >= 0) {
			int l = 32;
			if (!fallInstantly && world.isRegionLoaded(x - l, y - l, z - l, x + l, y + l, z + l)) {
				FallingBlockEntity fallingBlockEntity = new FallingBlockEntity(world, x + 0.5F, y + 0.5F, z + 0.5F, this.id);
				world.spawnEntity(fallingBlockEntity);
			} else {
				world.setBlock(x, y, z, 0);

				while (canFallThrough(world, x, y - 1, z) && y > 0) {
					y--;
				}

				if (y > 0) {
					world.setBlock(x, y, z, this.id);
				}
			}
		}
	}

	@Override
	public int getTickRate() {
		return 3;
	}

	public static boolean canFallThrough(World world, int x, int y, int z) {
		int i = world.getBlockId(x, y, z);
		if (i == 0) {
			return true;
		}

		if (i == Block.FIRE.id) {
			return true;
		}

		Material material = Block.BLOCKS[i].material;
		return material == Material.WATER ? true : material == Material.LAVA;
	}
}
