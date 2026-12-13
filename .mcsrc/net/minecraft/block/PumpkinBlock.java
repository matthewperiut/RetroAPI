package net.minecraft.block;

import net.minecraft.block.material.Material;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class PumpkinBlock extends Block {
	private boolean lit;

	protected PumpkinBlock(int id, int textureId, boolean lit) {
		super(id, Material.PUMPKIN);
		this.textureId = textureId;
		this.setTickRandomly(true);
		this.lit = (boolean)lit;
	}

	@Override
	public int getTexture(int side, int meta) {
		if (side == 1) {
			return this.textureId;
		}

		if (side == 0) {
			return this.textureId;
		}

		int i = this.textureId + 1 + 16;
		if (this.lit) {
			i++;
		}

		if (meta == 2 && side == 2) {
			return i;
		} else if (meta == 3 && side == 5) {
			return i;
		} else if (meta == 0 && side == 3) {
			return i;
		} else {
			return meta == 1 && side == 4 ? i : this.textureId + 16;
		}
	}

	@Override
	public int getTexture(int side) {
		if (side == 1) {
			return this.textureId;
		} else if (side == 0) {
			return this.textureId;
		} else {
			return side == 3 ? this.textureId + 1 + 16 : this.textureId + 16;
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		super.onPlaced(world, x, y, z);
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		int i = world.getBlockId(x, y, z);
		return (i == 0 || Block.BLOCKS[i].material.isReplaceable()) && world.shouldSuffocate(x, y - 1, z);
	}

	@Override
	public void onPlaced(World world, int x, int y, int z, LivingEntity placer) {
		int i = MathHelper.floor(placer.yaw * 4.0F / 360.0F + 2.5) & 3;
		world.setBlockMeta(x, y, z, i);
	}
}
