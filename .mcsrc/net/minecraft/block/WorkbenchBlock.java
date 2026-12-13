package net.minecraft.block;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class WorkbenchBlock extends Block {
	protected WorkbenchBlock(int id) {
		super(id, Material.WOOD);
		this.textureId = 59;
	}

	@Override
	public int getTexture(int side) {
		if (side == 1) {
			return this.textureId - 16;
		} else if (side == 0) {
			return Block.PLANKS.getTexture(0);
		} else {
			return side != 2 && side != 4 ? this.textureId : this.textureId + 1;
		}
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		if (world.isRemote) {
			return true;
		}

		player.openCraftingScreen(x, y, z);
		return true;
	}
}
