package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class CakeBlock extends Block {
	protected CakeBlock(int id, int textureId) {
		super(id, textureId, Material.CAKE);
		this.setTickRandomly(true);
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		int i = blockView.getBlockMeta(x, y, z);
		float f = 0.0625F;
		float g = (1 + i * 2) / 16.0F;
		float h = 0.5F;
		this.setBoundingBox(g, 0.0F, f, 1.0F - f, h, 1.0F - f);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setupRenderBoundingBox() {
		float f = 0.0625F;
		float g = 0.5F;
		this.setBoundingBox(f, 0.0F, f, 1.0F - f, g, 1.0F - f);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z);
		float f = 0.0625F;
		float g = (1 + i * 2) / 16.0F;
		float h = 0.5F;
		return Box.createCached(x + g, y, z + f, x + 1 - f, y + h - f, z + 1 - f);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public Box getBoundingBox(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z);
		float f = 0.0625F;
		float g = (1 + i * 2) / 16.0F;
		float h = 0.5F;
		return Box.createCached(x + g, y, z + f, x + 1 - f, y + h, z + 1 - f);
	}

	@Override
	public int getTexture(int side, int meta) {
		if (side == 1) {
			return this.textureId;
		} else if (side == 0) {
			return this.textureId + 3;
		} else {
			return meta > 0 && side == 4 ? this.textureId + 2 : this.textureId + 1;
		}
	}

	@Override
	public int getTexture(int side) {
		if (side == 1) {
			return this.textureId;
		} else {
			return side == 0 ? this.textureId + 3 : this.textureId + 1;
		}
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		this.tryEat(world, x, y, z, player);
		return true;
	}

	@Override
	public void onBlockBreakStart(World world, int x, int y, int z, PlayerEntity player) {
		this.tryEat(world, x, y, z, player);
	}

	private void tryEat(World world, int x, int y, int z, PlayerEntity player) {
		if (player.health < 20) {
			player.heal(3);
			int i = world.getBlockMeta(x, y, z) + 1;
			if (i >= 6) {
				world.setBlock(x, y, z, 0);
			} else {
				world.setBlockMeta(x, y, z, i);
				world.setBlockDirty(x, y, z);
			}
		}
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return !super.canPlaceAt(world, x, y, z) ? false : this.canGrow(world, x, y, z);
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (!this.canGrow(world, x, y, z)) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
		}
	}

	@Override
	public boolean canGrow(World world, int x, int y, int z) {
		return world.getMaterial(x, y - 1, z).isSolid();
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 0;
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return 0;
	}
}
