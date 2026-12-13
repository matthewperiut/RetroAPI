package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

public class SnowyBlock extends Block {
	protected SnowyBlock(int id, int textureId) {
		super(id, textureId, Material.SNOW_LAYER);
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.125F, 1.0F);
		this.setTickRandomly(true);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z) & 7;
		return i >= 3 ? Box.createCached(x + this.minX, y + this.minY, z + this.minZ, x + this.maxX, y + 0.5F, z + this.maxZ) : null;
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
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		int i = blockView.getBlockMeta(x, y, z) & 7;
		float f = 2 * (1 + i) / 16.0F;
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, f, 1.0F);
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		int i = world.getBlockId(x, y - 1, z);
		return i != 0 && Block.BLOCKS[i].isOpaque() ? world.getMaterial(x, y - 1, z).blocksMovement() : false;
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		this.breakIfCannotPlaceAt(world, x, y, z);
	}

	private boolean breakIfCannotPlaceAt(World world, int x, int y, int z) {
		if (!this.canPlaceAt(world, x, y, z)) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
			return false;
		} else {
			return true;
		}
	}

	@Override
	public void afterBreak(World world, PlayerEntity playerEntity, int x, int y, int z, int meta) {
		int i = Item.SNOWBALL.id;
		float f8 = 0.7F;
		double d = world.random.nextFloat() * f8 + (1.0F - f8) * 0.5;
		double e = world.random.nextFloat() * f8 + (1.0F - f8) * 0.5;
		double f11 = world.random.nextFloat() * f8 + (1.0F - f8) * 0.5;
		ItemEntity itemEntity = new ItemEntity(world, x + d, y + e, z + f11, new ItemStack(i, 1, 0));
		itemEntity.pickupDelay = 10;
		world.spawnEntity(itemEntity);
		world.setBlock(x, y, z, 0);
		playerEntity.increaseStat(Stats.MINE_BLOCK[this.id], 1);
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Item.SNOWBALL.id;
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 0;
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (world.getBrightness(LightType.BLOCK, x, y, z) > 11) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isSideVisible(BlockView blockView, int x, int y, int z, int side) {
		return side == 1 ? true : super.isSideVisible(blockView, x, y, z, side);
	}
}
