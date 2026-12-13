package net.minecraft.block;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public class FenceBlock extends Block {
	public FenceBlock(int id, int textureId) {
		super(id, textureId, Material.WOOD);
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		if (world.getBlockId(x, y - 1, z) == this.id) {
			return true;
		} else {
			return !world.getMaterial(x, y - 1, z).isSolid() ? false : super.canPlaceAt(world, x, y, z);
		}
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return Box.createCached(x, y, z, x + 1, y + 1.5F, z + 1);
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
		return 11;
	}
}
