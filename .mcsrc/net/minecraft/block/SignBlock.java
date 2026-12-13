package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class SignBlock extends BlockWithEntity {
	private Class<? extends BlockEntity> blockEntityClazz;
	private boolean standing;

	protected SignBlock(int id, Class<? extends BlockEntity> blockEntityClazz, boolean standing) {
		super(id, Material.WOOD);
		this.standing = (boolean)standing;
		this.textureId = 4;
		this.blockEntityClazz = blockEntityClazz;
		float f = 0.25F;
		float g = 1.0F;
		this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, g, 0.5F + f);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return null;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public Box getBoundingBox(World world, int x, int y, int z) {
		this.updateBoundingBox(world, x, y, z);
		return super.getBoundingBox(world, x, y, z);
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		if (!this.standing) {
			int i5 = blockView.getBlockMeta(x, y, z);
			float f = 0.28125F;
			float g = 0.78125F;
			float h = 0.0F;
			float i9 = 1.0F;
			float j = 0.125F;
			this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
			if (i5 == 2) {
				this.setBoundingBox(h, f, 1.0F - j, i9, g, 1.0F);
			}

			if (i5 == 3) {
				this.setBoundingBox(h, f, 0.0F, i9, g, j);
			}

			if (i5 == 4) {
				this.setBoundingBox(1.0F - j, f, h, 1.0F, g, i9);
			}

			if (i5 == 5) {
				this.setBoundingBox(0.0F, f, h, j, g, i9);
			}
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return -1;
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
	protected BlockEntity createBlockEntity() {
		try {
			return this.blockEntityClazz.newInstance();
		} catch (Exception exception) {
			throw new RuntimeException(exception);
		}
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Item.SIGN.id;
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		int i = 0;
		if (this.standing) {
			if (!world.getMaterial(x, y - 1, z).isSolid()) {
				i = 1;
			}
		} else {
			int j = world.getBlockMeta(x, y, z);
			i = 1;
			if (j == 2 && world.getMaterial(x, y, z + 1).isSolid()) {
				i = 0;
			}

			if (j == 3 && world.getMaterial(x, y, z - 1).isSolid()) {
				i = 0;
			}

			if (j == 4 && world.getMaterial(x + 1, y, z).isSolid()) {
				i = 0;
			}

			if (j == 5 && world.getMaterial(x - 1, y, z).isSolid()) {
				i = 0;
			}
		}

		if (i != 0) {
			this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
			world.setBlock(x, y, z, 0);
		}

		super.neighborUpdate(world, x, y, z, id);
	}
}
