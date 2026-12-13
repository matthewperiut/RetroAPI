package net.minecraft.block;

import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class TntBlock extends Block {
	public TntBlock(int id, int textureId) {
		super(id, textureId, Material.TNT);
	}

	@Override
	public int getTexture(int side) {
		if (side == 0) {
			return this.textureId + 2;
		} else {
			return side == 1 ? this.textureId + 1 : this.textureId;
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		super.onPlaced(world, x, y, z);
		if (world.isPowered(x, y, z)) {
			this.onMetadataChange(world, x, y, z, 1);
			world.setBlock(x, y, z, 0);
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (id > 0 && Block.BLOCKS[id].canEmitRedstonePower() && world.isPowered(x, y, z)) {
			this.onMetadataChange(world, x, y, z, 1);
			world.setBlock(x, y, z, 0);
		}
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 0;
	}

	@Override
	public void onDestroyedByExplosion(World world, int x, int y, int z) {
		TntEntity tntEntity = new TntEntity(world, x + 0.5F, y + 0.5F, z + 0.5F);
		tntEntity.fuse = world.random.nextInt(tntEntity.fuse / 4) + tntEntity.fuse / 8;
		world.spawnEntity(tntEntity);
	}

	@Override
	public void onMetadataChange(World world, int x, int y, int z, int meta) {
		if (!world.isRemote) {
			if ((meta & 1) == 0) {
				this.dropStack(world, x, y, z, new ItemStack(Block.TNT.id, 1, 0));
			} else {
				TntEntity tntEntity = new TntEntity(world, x + 0.5F, y + 0.5F, z + 0.5F);
				world.spawnEntity(tntEntity);
				world.playSound(tntEntity, "random.fuse", 1.0F, 1.0F);
			}
		}
	}

	@Override
	public void onBlockBreakStart(World world, int x, int y, int z, PlayerEntity player) {
		if (player.getHand() != null && player.getHand().itemId == Item.FLINT_AND_STEEL.id) {
			world.setBlockMetaWithoutNotifyingNeighbors(x, y, z, 1);
		}

		super.onBlockBreakStart(world, x, y, z, player);
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		return super.onUse(world, x, y, z, player);
	}
}
