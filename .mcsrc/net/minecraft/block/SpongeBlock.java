package net.minecraft.block;

import net.minecraft.block.material.Material;
import net.minecraft.world.World;

public class SpongeBlock extends Block {
	protected SpongeBlock(int id) {
		super(id, Material.SPONGE);
		this.textureId = 48;
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		int i = 2;

		for (int j = x - i; j <= x + i; j++) {
			for (int k = y - i; k <= y + i; k++) {
				for (int l = z - i; l <= z + i; l++) {
					if (world.getMaterial(j, k, l) == Material.WATER) {
					}
				}
			}
		}
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		int i = 2;

		for (int j = x - i; j <= x + i; j++) {
			for (int k = y - i; k <= y + i; k++) {
				for (int l = z - i; l <= z + i; l++) {
					world.notifyNeighbors(j, k, l, world.getBlockId(j, k, l));
				}
			}
		}
	}
}
