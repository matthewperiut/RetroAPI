package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class CropBlock extends PlantBlock {
	protected CropBlock(int i, int j) {
		super(i, j);
		this.textureId = j;
		this.setTickRandomly(true);
		float f = 0.5F;
		this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, 0.25F, 0.5F + f);
	}

	@Override
	protected boolean canPlantOnTop(int id) {
		return id == Block.FARMLAND.id;
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		super.onTick(world, x, y, z, random);
		if (world.getLightLevel(x, y + 1, z) >= 9) {
			int i = world.getBlockMeta(x, y, z);
			if (i < 7) {
				float f = this.getAvailableMoisture(world, x, y, z);
				if (random.nextInt((int)(100.0F / f)) == 0) {
					world.setBlockMeta(x, y, z, ++i);
				}
			}
		}
	}

	public void applyFullGrowth(World world, int x, int y, int z) {
		world.setBlockMeta(x, y, z, 7);
	}

	private float getAvailableMoisture(World world, int x, int y, int z) {
		float f = 1.0F;
		int i = world.getBlockId(x, y, z - 1);
		int j = world.getBlockId(x, y, z + 1);
		int k = world.getBlockId(x - 1, y, z);
		int l = world.getBlockId(x + 1, y, z);
		int m = world.getBlockId(x - 1, y, z - 1);
		int n = world.getBlockId(x + 1, y, z - 1);
		int o = world.getBlockId(x + 1, y, z + 1);
		int p = world.getBlockId(x - 1, y, z + 1);
		int q = k != this.id && l != this.id ? 0 : 1;
		int r = i != this.id && j != this.id ? 0 : 1;
		int s = m != this.id && n != this.id && o != this.id && p != this.id ? 0 : 1;

		for (int t = x - 1; t <= x + 1; t++) {
			for (int u = z - 1; u <= z + 1; u++) {
				int v = world.getBlockId(t, y - 1, u);
				float g = 0.0F;
				if (v == Block.FARMLAND.id) {
					g = 1.0F;
					if (world.getBlockMeta(t, y - 1, u) > 0) {
						g = 3.0F;
					}
				}

				if (t != x || u != z) {
					g /= 4.0F;
				}

				f += g;
			}
		}

		if (s != 0 || q != 0 && r != 0) {
			f /= 2.0F;
		}

		return f;
	}

	@Override
	public int getTexture(int side, int meta) {
		if (meta < 0) {
			meta = 7;
		}

		return this.textureId + meta;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 6;
	}

	@Override
	public void dropStacks(World world, int x, int y, int z, int meta, float luck) {
		super.dropStacks(world, x, y, z, meta, luck);
		if (!world.isRemote) {
			for (int i7 = 0; i7 < 3; i7++) {
				if (world.random.nextInt(15) <= meta) {
					float f = 0.7F;
					float g = world.random.nextFloat() * f + (1.0F - f) * 0.5F;
					float h = world.random.nextFloat() * f + (1.0F - f) * 0.5F;
					float i11 = world.random.nextFloat() * f + (1.0F - f) * 0.5F;
					ItemEntity itemEntity = new ItemEntity(world, x + g, y + h, z + i11, new ItemStack(Item.SEEDS));
					itemEntity.pickupDelay = 10;
					world.spawnEntity(itemEntity);
				}
			}
		}
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return blockMeta == 7 ? Item.WHEAT.id : -1;
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 1;
	}
}
