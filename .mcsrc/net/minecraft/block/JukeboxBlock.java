package net.minecraft.block;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.JukeboxBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class JukeboxBlock extends BlockWithEntity {
	protected JukeboxBlock(int id, int textureId) {
		super(id, textureId, Material.WOOD);
	}

	@Override
	public int getTexture(int side) {
		return this.textureId + (side == 1 ? 1 : 0);
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		if (world.getBlockMeta(x, y, z) == 0) {
			return false;
		}

		this.tryEjectRecord(world, x, y, z);
		return true;
	}

	public void insertRecord(World world, int x, int y, int z, int id) {
		if (!world.isRemote) {
			JukeboxBlockEntity jukeboxBlockEntity = (JukeboxBlockEntity)world.getBlockEntity(x, y, z);
			jukeboxBlockEntity.recordId = id;
			jukeboxBlockEntity.markDirty();
			world.setBlockMeta(x, y, z, 1);
		}
	}

	public void tryEjectRecord(World world, int x, int y, int z) {
		if (!world.isRemote) {
			JukeboxBlockEntity jukeboxBlockEntity = (JukeboxBlockEntity)world.getBlockEntity(x, y, z);
			int i = jukeboxBlockEntity.recordId;
			if (i != 0) {
				world.worldEvent(1005, x, y, z, 0);
				world.playStreaming(null, x, y, z);
				jukeboxBlockEntity.recordId = 0;
				jukeboxBlockEntity.markDirty();
				world.setBlockMeta(x, y, z, 0);
				int j = i;
				float f8 = 0.7F;
				double d = world.random.nextFloat() * f8 + (1.0F - f8) * 0.5;
				double e = world.random.nextFloat() * f8 + (1.0F - f8) * 0.2 + 0.6;
				double f11 = world.random.nextFloat() * f8 + (1.0F - f8) * 0.5;
				ItemEntity itemEntity = new ItemEntity(world, x + d, y + e, z + f11, new ItemStack(j, 1, 0));
				itemEntity.pickupDelay = 10;
				world.spawnEntity(itemEntity);
			}
		}
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		this.tryEjectRecord(world, x, y, z);
		super.onBreak(world, x, y, z);
	}

	@Override
	public void dropStacks(World world, int x, int y, int z, int meta, float luck) {
		if (!world.isRemote) {
			super.dropStacks(world, x, y, z, meta, luck);
		}
	}

	@Override
	protected BlockEntity createBlockEntity() {
		return new JukeboxBlockEntity();
	}
}
