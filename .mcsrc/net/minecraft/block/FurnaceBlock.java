package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class FurnaceBlock extends BlockWithEntity {
	private Random random = new Random();
	private final boolean lit;
	private static boolean ignoreBlockRemoval = false;

	protected FurnaceBlock(int id, boolean lit) {
		super(id, Material.STONE);
		this.lit = (boolean)lit;
		this.textureId = 45;
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Block.FURNACE.id;
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		super.onPlaced(world, x, y, z);
		this.updateDirection(world, x, y, z);
	}

	private void updateDirection(World world, int x, int y, int z) {
		if (!world.isRemote) {
			int i = world.getBlockId(x, y, z - 1);
			int j = world.getBlockId(x, y, z + 1);
			int k = world.getBlockId(x - 1, y, z);
			int l = world.getBlockId(x + 1, y, z);
			int m = 3;
			if (Block.BLOCKS_OPAQUE[i] && !Block.BLOCKS_OPAQUE[j]) {
				m = 3;
			}

			if (Block.BLOCKS_OPAQUE[j] && !Block.BLOCKS_OPAQUE[i]) {
				m = 2;
			}

			if (Block.BLOCKS_OPAQUE[k] && !Block.BLOCKS_OPAQUE[l]) {
				m = 5;
			}

			if (Block.BLOCKS_OPAQUE[l] && !Block.BLOCKS_OPAQUE[k]) {
				m = 4;
			}

			world.setBlockMeta(x, y, z, m);
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getTextureId(BlockView blockView, int x, int y, int z, int side) {
		if (side == 1) {
			return this.textureId + 17;
		} else if (side == 0) {
			return this.textureId + 17;
		} else {
			int i = blockView.getBlockMeta(x, y, z);
			if (side != i) {
				return this.textureId;
			} else {
				return this.lit ? this.textureId + 16 : this.textureId - 1;
			}
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void randomDisplayTick(World world, int x, int y, int z, Random random) {
		if (this.lit) {
			int i6 = world.getBlockMeta(x, y, z);
			float f = x + 0.5F;
			float g = y + 0.0F + random.nextFloat() * 6.0F / 16.0F;
			float h = z + 0.5F;
			float i10 = 0.52F;
			float j = random.nextFloat() * 0.6F - 0.3F;
			if (i6 == 4) {
				world.addParticle("smoke", f - i10, g, h + j, 0.0, 0.0, 0.0);
				world.addParticle("flame", f - i10, g, h + j, 0.0, 0.0, 0.0);
			} else if (i6 == 5) {
				world.addParticle("smoke", f + i10, g, h + j, 0.0, 0.0, 0.0);
				world.addParticle("flame", f + i10, g, h + j, 0.0, 0.0, 0.0);
			} else if (i6 == 2) {
				world.addParticle("smoke", f + j, g, h - i10, 0.0, 0.0, 0.0);
				world.addParticle("flame", f + j, g, h - i10, 0.0, 0.0, 0.0);
			} else if (i6 == 3) {
				world.addParticle("smoke", f + j, g, h + i10, 0.0, 0.0, 0.0);
				world.addParticle("flame", f + j, g, h + i10, 0.0, 0.0, 0.0);
			}
		}
	}

	@Override
	public int getTexture(int side) {
		if (side == 1) {
			return this.textureId + 17;
		} else if (side == 0) {
			return this.textureId + 17;
		} else {
			return side == 3 ? this.textureId - 1 : this.textureId;
		}
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		if (world.isRemote) {
			return true;
		}

		FurnaceBlockEntity furnaceBlockEntity = (FurnaceBlockEntity)world.getBlockEntity(x, y, z);
		player.openFurnaceScreen(furnaceBlockEntity);
		return true;
	}

	public static void updateLitState(boolean lit, World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z);
		BlockEntity blockEntity = world.getBlockEntity(x, y, z);
		ignoreBlockRemoval = true;
		if (lit) {
			world.setBlock(x, y, z, Block.LIT_FURNACE.id);
		} else {
			world.setBlock(x, y, z, Block.FURNACE.id);
		}

		ignoreBlockRemoval = false;
		world.setBlockMeta(x, y, z, i);
		blockEntity.cancelRemoval();
		world.setBlockEntity(x, y, z, blockEntity);
	}

	@Override
	protected BlockEntity createBlockEntity() {
		return new FurnaceBlockEntity();
	}

	@Override
	public void onPlaced(World world, int x, int y, int z, LivingEntity placer) {
		int i = MathHelper.floor(placer.yaw * 4.0F / 360.0F + 0.5) & 3;
		if (i == 0) {
			world.setBlockMeta(x, y, z, 2);
		}

		if (i == 1) {
			world.setBlockMeta(x, y, z, 5);
		}

		if (i == 2) {
			world.setBlockMeta(x, y, z, 3);
		}

		if (i == 3) {
			world.setBlockMeta(x, y, z, 4);
		}
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		if (!ignoreBlockRemoval) {
			FurnaceBlockEntity furnaceBlockEntity = (FurnaceBlockEntity)world.getBlockEntity(x, y, z);

			for (int i6 = 0; i6 < furnaceBlockEntity.size(); i6++) {
				ItemStack itemStack = furnaceBlockEntity.getStack(i6);
				if (itemStack != null) {
					float f = this.random.nextFloat() * 0.8F + 0.1F;
					float g = this.random.nextFloat() * 0.8F + 0.1F;
					float h = this.random.nextFloat() * 0.8F + 0.1F;

					while (itemStack.count > 0) {
						int j = this.random.nextInt(21) + 10;
						if (j > itemStack.count) {
							j = itemStack.count;
						}

						itemStack.count -= j;
						ItemEntity itemEntity = new ItemEntity(world, x + f, y + g, z + h, new ItemStack(itemStack.itemId, j, itemStack.getDamage()));
						float i13 = 0.05F;
						itemEntity.velocityX = (float)this.random.nextGaussian() * i13;
						itemEntity.velocityY = (float)this.random.nextGaussian() * i13 + 0.2F;
						itemEntity.velocityZ = (float)this.random.nextGaussian() * i13;
						world.spawnEntity(itemEntity);
					}
				}
			}
		}

		super.onBreak(world, x, y, z);
	}
}
