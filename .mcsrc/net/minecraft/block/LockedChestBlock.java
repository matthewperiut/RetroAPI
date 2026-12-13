package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class LockedChestBlock extends Block {
	protected LockedChestBlock(int id) {
		super(id, Material.WOOD);
		this.textureId = 26;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getTextureId(BlockView blockView, int x, int y, int z, int side) {
		if (side == 1) {
			return this.textureId - 1;
		}

		if (side == 0) {
			return this.textureId - 1;
		}

		int i = blockView.getBlockId(x, y, z - 1);
		int j = blockView.getBlockId(x, y, z + 1);
		int k = blockView.getBlockId(x - 1, y, z);
		int l = blockView.getBlockId(x + 1, y, z);
		int m = 3;
		if (Block.BLOCKS_OPAQUE[i] && !Block.BLOCKS_OPAQUE[j]) {
			m = 3;
		}

		if (Block.BLOCKS_OPAQUE[j] && !Block.BLOCKS_OPAQUE[i]) {
			m = 2;
		}

		if (Block.BLOCKS_OPAQUE[k] && !Block.BLOCKS_OPAQUE[l]) {
			m = 5;
		}

		if (Block.BLOCKS_OPAQUE[l] && !Block.BLOCKS_OPAQUE[k]) {
			m = 4;
		}

		return side == m ? this.textureId + 1 : this.textureId;
	}

	@Override
	public int getTexture(int side) {
		if (side == 1) {
			return this.textureId - 1;
		} else if (side == 0) {
			return this.textureId - 1;
		} else {
			return side == 3 ? this.textureId + 1 : this.textureId;
		}
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return true;
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		world.setBlock(x, y, z, 0);
	}
}
