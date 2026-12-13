package net.minecraft.block;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class TrapdoorBlock extends Block {
	protected TrapdoorBlock(int i, Material material) {
		super(i, material);
		this.textureId = 84;
		if (material == Material.METAL) {
			this.textureId++;
		}

		float f = 0.5F;
		float g = 1.0F;
		this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, g, 0.5F + f);
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 0;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public Box getBoundingBox(World world, int x, int y, int z) {
		this.updateBoundingBox(world, x, y, z);
		return super.getBoundingBox(world, x, y, z);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		this.updateBoundingBox(world, x, y, z);
		return super.getCollisionShape(world, x, y, z);
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		this.updateBoundingBox(blockView.getBlockMeta(x, y, z));
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setupRenderBoundingBox() {
		float f = 0.1875F;
		this.setBoundingBox(0.0F, 0.5F - f / 2.0F, 0.0F, 1.0F, 0.5F + f / 2.0F, 1.0F);
	}

	public void updateBoundingBox(int meta) {
		float f = 0.1875F;
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, f, 1.0F);
		if (isOpen(meta)) {
			if ((meta & 3) == 0) {
				this.setBoundingBox(0.0F, 0.0F, 1.0F - f, 1.0F, 1.0F, 1.0F);
			}

			if ((meta & 3) == 1) {
				this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, f);
			}

			if ((meta & 3) == 2) {
				this.setBoundingBox(1.0F - f, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
			}

			if ((meta & 3) == 3) {
				this.setBoundingBox(0.0F, 0.0F, 0.0F, f, 1.0F, 1.0F);
			}
		}
	}

	@Override
	public void onBlockBreakStart(World world, int x, int y, int z, PlayerEntity player) {
		this.onUse(world, x, y, z, player);
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		if (this.material == Material.METAL) {
			return true;
		}

		int i = world.getBlockMeta(x, y, z);
		world.setBlockMeta(x, y, z, i ^ 4);
		world.worldEvent(player, 1003, x, y, z, 0);
		return true;
	}

	public void setOpen(World world, int x, int y, int z, boolean open) {
		int i = world.getBlockMeta(x, y, z);
		int j = (i & 4) > 0 ? 1 : 0;
		if (j != open) {
			world.setBlockMeta(x, y, z, i ^ 4);
			world.worldEvent(null, 1003, x, y, z, 0);
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (!world.isRemote) {
			int i = world.getBlockMeta(x, y, z);
			int j = x;
			int k = z;
			if ((i & 3) == 0) {
				k++;
			}

			if ((i & 3) == 1) {
				k--;
			}

			if ((i & 3) == 2) {
				j++;
			}

			if ((i & 3) == 3) {
				j--;
			}

			if (!world.shouldSuffocate(j, y, k)) {
				world.setBlock(x, y, z, 0);
				this.dropStacks(world, x, y, z, i);
			}

			if (id > 0 && Block.BLOCKS[id].canEmitRedstonePower()) {
				int l = world.isPowered(x, y, z);
				this.setOpen(world, x, y, z, (boolean)l);
			}
		}
	}

	@Override
	public HitResult raycast(World world, int x, int y, int z, Vec3d startPos, Vec3d endPos) {
		this.updateBoundingBox(world, x, y, z);
		return super.raycast(world, x, y, z, startPos, endPos);
	}

	@Override
	public void onPlaced(World world, int x, int y, int z, int direction) {
		int i = 0;
		if (direction == 2) {
			i = 0;
		}

		if (direction == 3) {
			i = 1;
		}

		if (direction == 4) {
			i = 2;
		}

		if (direction == 5) {
			i = 3;
		}

		world.setBlockMeta(x, y, z, i);
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z, int side) {
		if (side == 0) {
			return false;
		}

		if (side == 1) {
			return false;
		}

		if (side == 2) {
			z++;
		}

		if (side == 3) {
			z--;
		}

		if (side == 4) {
			x++;
		}

		if (side == 5) {
			x--;
		}

		return world.shouldSuffocate(x, y, z);
	}

	public static boolean isOpen(int meta) {
		return (meta & 4) != 0;
	}
}
