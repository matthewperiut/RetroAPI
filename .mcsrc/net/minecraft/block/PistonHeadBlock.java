package net.minecraft.block;

import java.util.ArrayList;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class PistonHeadBlock extends Block {
	private int pistonHeadSprite = -1;

	public PistonHeadBlock(int id, int textureId) {
		super(id, textureId, Material.PISTON);
		this.setSoundGroup(STONE_SOUND_GROUP);
		this.setHardness(0.5F);
	}

	@Environment(EnvType.CLIENT)
	public void setSprite(int sprite) {
		this.pistonHeadSprite = sprite;
	}

	@Environment(EnvType.CLIENT)
	public void clearSprite() {
		this.pistonHeadSprite = -1;
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		super.onBreak(world, x, y, z);
		int i = world.getBlockMeta(x, y, z);
		int j = PistonConstants.TEXTURE_SIDES[getFacing(i)];
		x += PistonConstants.HEAD_OFFSET_X[j];
		y += PistonConstants.HEAD_OFFSET_Y[j];
		z += PistonConstants.HEAD_OFFSET_Z[j];
		int k = world.getBlockId(x, y, z);
		if (k == Block.PISTON.id || k == Block.STICKY_PISTON.id) {
			i = world.getBlockMeta(x, y, z);
			if (PistonBlock.isExtended(i)) {
				Block.BLOCKS[k].dropStacks(world, x, y, z, i);
				world.setBlock(x, y, z, 0);
			}
		}
	}

	@Override
	public int getTexture(int side, int meta) {
		int i = getFacing(meta);
		if (side == i) {
			if (this.pistonHeadSprite >= 0) {
				return this.pistonHeadSprite;
			} else {
				return (meta & 8) != 0 ? this.textureId - 1 : this.textureId;
			}
		} else {
			return side == PistonConstants.TEXTURE_SIDES[i] ? 107 : 108;
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 17;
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
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return false;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z, int side) {
		return false;
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 0;
	}

	@Override
	public void addIntersectingBoundingBox(World world, int x, int y, int z, Box box, ArrayList boxes) {
		int i = world.getBlockMeta(x, y, z);
		switch (getFacing(i)) {
			case 0:
				this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.25F, 1.0F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
				this.setBoundingBox(0.375F, 0.25F, 0.375F, 0.625F, 1.0F, 0.625F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
				break;
			case 1:
				this.setBoundingBox(0.0F, 0.75F, 0.0F, 1.0F, 1.0F, 1.0F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
				this.setBoundingBox(0.375F, 0.0F, 0.375F, 0.625F, 0.75F, 0.625F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
				break;
			case 2:
				this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.25F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
				this.setBoundingBox(0.25F, 0.375F, 0.25F, 0.75F, 0.625F, 1.0F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
				break;
			case 3:
				this.setBoundingBox(0.0F, 0.0F, 0.75F, 1.0F, 1.0F, 1.0F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
				this.setBoundingBox(0.25F, 0.375F, 0.0F, 0.75F, 0.625F, 0.75F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
				break;
			case 4:
				this.setBoundingBox(0.0F, 0.0F, 0.0F, 0.25F, 1.0F, 1.0F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
				this.setBoundingBox(0.375F, 0.25F, 0.25F, 0.625F, 0.75F, 1.0F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
				break;
			case 5:
				this.setBoundingBox(0.75F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
				this.setBoundingBox(0.0F, 0.375F, 0.25F, 0.75F, 0.625F, 0.75F);
				super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
		}

		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		int i = blockView.getBlockMeta(x, y, z);
		switch (getFacing(i)) {
			case 0:
				this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.25F, 1.0F);
				break;
			case 1:
				this.setBoundingBox(0.0F, 0.75F, 0.0F, 1.0F, 1.0F, 1.0F);
				break;
			case 2:
				this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.25F);
				break;
			case 3:
				this.setBoundingBox(0.0F, 0.0F, 0.75F, 1.0F, 1.0F, 1.0F);
				break;
			case 4:
				this.setBoundingBox(0.0F, 0.0F, 0.0F, 0.25F, 1.0F, 1.0F);
				break;
			case 5:
				this.setBoundingBox(0.75F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		int i = getFacing(world.getBlockMeta(x, y, z));
		int j = world.getBlockId(x - PistonConstants.HEAD_OFFSET_X[i], y - PistonConstants.HEAD_OFFSET_Y[i], z - PistonConstants.HEAD_OFFSET_Z[i]);
		if (j != Block.PISTON.id && j != Block.STICKY_PISTON.id) {
			world.setBlock(x, y, z, 0);
		} else {
			Block.BLOCKS[j].neighborUpdate(world, x - PistonConstants.HEAD_OFFSET_X[i], y - PistonConstants.HEAD_OFFSET_Y[i], z - PistonConstants.HEAD_OFFSET_Z[i], id);
		}
	}

	public static int getFacing(int meta) {
		return meta & 7;
	}
}
