package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.PistonBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class PistonExtensionBlock extends BlockWithEntity {
	public PistonExtensionBlock(int id) {
		super(id, Material.PISTON);
		this.setHardness(-1.0F);
	}

	@Override
	protected BlockEntity createBlockEntity() {
		return null;
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		BlockEntity blockEntity = world.getBlockEntity(x, y, z);
		if (blockEntity != null && blockEntity instanceof PistonBlockEntity) {
			((PistonBlockEntity)blockEntity).finish();
		} else {
			super.onBreak(world, x, y, z);
		}
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return false;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z, int side) {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return -1;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		if (!world.isRemote && world.getBlockEntity(x, y, z) == null) {
			world.setBlock(x, y, z, 0);
			return true;
		} else {
			return false;
		}
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return 0;
	}

	@Override
	public void dropStacks(World world, int x, int y, int z, int meta, float luck) {
		if (!world.isRemote) {
			PistonBlockEntity pistonBlockEntity = this.getPistonBlockEntity(world, x, y, z);
			if (pistonBlockEntity != null) {
				Block.BLOCKS[pistonBlockEntity.getPushedBlockId()].dropStacks(world, x, y, z, pistonBlockEntity.getPushedBlockData());
			}
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (!world.isRemote && world.getBlockEntity(x, y, z) == null) {
		}
	}

	public static BlockEntity createPistonBlockEntity(int blockId, int blockMeta, int facing, boolean extending, boolean source) {
		return new PistonBlockEntity(blockId, blockMeta, facing, extending, source);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		PistonBlockEntity pistonBlockEntity = this.getPistonBlockEntity(world, x, y, z);
		if (pistonBlockEntity == null) {
			return null;
		}

		float f = pistonBlockEntity.getProgress(0.0F);
		if (pistonBlockEntity.isExtending()) {
			f = 1.0F - f;
		}

		return this.getPushedBlockCollisionShape(world, x, y, z, pistonBlockEntity.getPushedBlockId(), f, pistonBlockEntity.getFacing());
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		PistonBlockEntity pistonBlockEntity = this.getPistonBlockEntity(blockView, x, y, z);
		if (pistonBlockEntity != null) {
			Block block = Block.BLOCKS[pistonBlockEntity.getPushedBlockId()];
			if (block == null || block == this) {
				return;
			}

			block.updateBoundingBox(blockView, x, y, z);
			float f = pistonBlockEntity.getProgress(0.0F);
			if (pistonBlockEntity.isExtending()) {
				f = 1.0F - f;
			}

			int i = pistonBlockEntity.getFacing();
			this.minX = block.minX - PistonConstants.HEAD_OFFSET_X[i] * f;
			this.minY = block.minY - PistonConstants.HEAD_OFFSET_Y[i] * f;
			this.minZ = block.minZ - PistonConstants.HEAD_OFFSET_Z[i] * f;
			this.maxX = block.maxX - PistonConstants.HEAD_OFFSET_X[i] * f;
			this.maxY = block.maxY - PistonConstants.HEAD_OFFSET_Y[i] * f;
			this.maxZ = block.maxZ - PistonConstants.HEAD_OFFSET_Z[i] * f;
		}
	}

	public Box getPushedBlockCollisionShape(World world, int x, int y, int z, int blockId, float sizeMultiplier, int facing) {
		if (blockId != 0 && blockId != this.id) {
			Box box = Block.BLOCKS[blockId].getCollisionShape(world, x, y, z);
			if (box == null) {
				return null;
			}

			box.minX = box.minX - PistonConstants.HEAD_OFFSET_X[facing] * sizeMultiplier;
			box.maxX = box.maxX - PistonConstants.HEAD_OFFSET_X[facing] * sizeMultiplier;
			box.minY = box.minY - PistonConstants.HEAD_OFFSET_Y[facing] * sizeMultiplier;
			box.maxY = box.maxY - PistonConstants.HEAD_OFFSET_Y[facing] * sizeMultiplier;
			box.minZ = box.minZ - PistonConstants.HEAD_OFFSET_Z[facing] * sizeMultiplier;
			box.maxZ = box.maxZ - PistonConstants.HEAD_OFFSET_Z[facing] * sizeMultiplier;
			return box;
		} else {
			return null;
		}
	}

	private PistonBlockEntity getPistonBlockEntity(BlockView blockView, int x, int y, int z) {
		BlockEntity blockEntity = blockView.getBlockEntity(x, y, z);
		return blockEntity != null && blockEntity instanceof PistonBlockEntity ? (PistonBlockEntity)blockEntity : null;
	}
}
