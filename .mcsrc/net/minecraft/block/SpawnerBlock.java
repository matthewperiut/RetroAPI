package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.material.Material;

public class SpawnerBlock extends BlockWithEntity {
	protected SpawnerBlock(int id, int textureId) {
		super(id, textureId, Material.STONE);
	}

	@Override
	protected BlockEntity createBlockEntity() {
		return new MobSpawnerBlockEntity();
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return 0;
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 0;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}
}
