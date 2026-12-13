package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class DoorBlock extends Block {
	protected DoorBlock(int i, Material material) {
		super(i, material);
		this.textureId = 97;
		if (material == Material.METAL) {
			this.textureId++;
		}

		float f = 0.5F;
		float g = 1.0F;
		this.setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, g, 0.5F + f);
	}

	@Override
	public int getTexture(int side, int meta) {
		if (side != 0 && side != 1) {
			int i = this.setOpen(meta);
			if ((i == 0 || i == 2) ^ side <= 3) {
				return this.textureId;
			}

			int j = i / 2 + (side & 1 ^ i);
			j += (meta & 4) / 4;
			int k = this.textureId - (meta & 8) * 2;
			if ((j & 1) != 0) {
				k = -k;
			}

			return k;
		} else {
			return this.textureId;
		}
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
		return 7;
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
		this.rotate(this.setOpen(blockView.getBlockMeta(x, y, z)));
	}

	public void rotate(int meta) {
		float f = 0.1875F;
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 1.0F);
		if (meta == 0) {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, f);
		}

		if (meta == 1) {
			this.setBoundingBox(1.0F - f, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		}

		if (meta == 2) {
			this.setBoundingBox(0.0F, 0.0F, 1.0F - f, 1.0F, 1.0F, 1.0F);
		}

		if (meta == 3) {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, f, 1.0F, 1.0F);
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
		if ((i & 8) != 0) {
			if (world.getBlockId(x, y - 1, z) == this.id) {
				this.onUse(world, x, y - 1, z, player);
			}

			return true;
		} else {
			if (world.getBlockId(x, y + 1, z) == this.id) {
				world.setBlockMeta(x, y + 1, z, (i ^ 4) + 8);
			}

			world.setBlockMeta(x, y, z, i ^ 4);
			world.setBlocksDirty(x, y - 1, z, x, y, z);
			world.worldEvent(player, 1003, x, y, z, 0);
			return true;
		}
	}

	public void setOpen(World world, int x, int y, int z, boolean open) {
		int i = world.getBlockMeta(x, y, z);
		if ((i & 8) != 0) {
			if (world.getBlockId(x, y - 1, z) == this.id) {
				this.setOpen(world, x, y - 1, z, (boolean)open);
			}
		} else {
			int j = (world.getBlockMeta(x, y, z) & 4) > 0 ? 1 : 0;
			if (j != open) {
				if (world.getBlockId(x, y + 1, z) == this.id) {
					world.setBlockMeta(x, y + 1, z, (i ^ 4) + 8);
				}

				world.setBlockMeta(x, y, z, i ^ 4);
				world.setBlocksDirty(x, y - 1, z, x, y, z);
				world.worldEvent(null, 1003, x, y, z, 0);
			}
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		int i = world.getBlockMeta(x, y, z);
		if ((i & 8) != 0) {
			if (world.getBlockId(x, y - 1, z) != this.id) {
				world.setBlock(x, y, z, 0);
			}

			if (id > 0 && Block.BLOCKS[id].canEmitRedstonePower()) {
				this.neighborUpdate(world, x, y - 1, z, id);
			}
		} else {
			int j = 0;
			if (world.getBlockId(x, y + 1, z) != this.id) {
				world.setBlock(x, y, z, 0);
				j = 1;
			}

			if (!world.shouldSuffocate(x, y - 1, z)) {
				world.setBlock(x, y, z, 0);
				j = 1;
				if (world.getBlockId(x, y + 1, z) == this.id) {
					world.setBlock(x, y + 1, z, 0);
				}
			}

			if (j != 0) {
				if (!world.isRemote) {
					this.dropStacks(world, x, y, z, i);
				}
			} else if (id > 0 && Block.BLOCKS[id].canEmitRedstonePower()) {
				int k = !world.isPowered(x, y, z) && !world.isPowered(x, y + 1, z) ? 0 : 1;
				this.setOpen(world, x, y, z, (boolean)k);
			}
		}
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		if ((blockMeta & 8) != 0) {
			return 0;
		} else {
			return this.material == Material.METAL ? Item.IRON_DOOR.id : Item.WOODEN_DOOR.id;
		}
	}

	@Override
	public HitResult raycast(World world, int x, int y, int z, Vec3d startPos, Vec3d endPos) {
		this.updateBoundingBox(world, x, y, z);
		return super.raycast(world, x, y, z, startPos, endPos);
	}

	public int setOpen(int meta) {
		return (meta & 4) == 0 ? meta - 1 & 3 : meta & 3;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return y >= 127 ? false : world.shouldSuffocate(x, y - 1, z) && super.canPlaceAt(world, x, y, z) && super.canPlaceAt(world, x, y + 1, z);
	}

	public static boolean getOpen(int meta) {
		return (meta & 4) != 0;
	}

	@Override
	public int getPistonBehavior() {
		return 1;
	}
}
