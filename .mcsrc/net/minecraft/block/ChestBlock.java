package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.DoubleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class ChestBlock extends BlockWithEntity {
	private Random random = new Random();

	protected ChestBlock(int id) {
		super(id, Material.WOOD);
		this.textureId = 26;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getTextureId(BlockView blockView, int x, int y, int z, int side) {
		if (side == 1) {
			return this.textureId - 1;
		}

		if (side == 0) {
			return this.textureId - 1;
		}

		int i = blockView.getBlockId(x, y, z - 1);
		int j = blockView.getBlockId(x, y, z + 1);
		int k = blockView.getBlockId(x - 1, y, z);
		int l = blockView.getBlockId(x + 1, y, z);
		if (i != this.id && j != this.id) {
			if (k != this.id && l != this.id) {
				int o = 3;
				if (Block.BLOCKS_OPAQUE[i] && !Block.BLOCKS_OPAQUE[j]) {
					o = 3;
				}

				if (Block.BLOCKS_OPAQUE[j] && !Block.BLOCKS_OPAQUE[i]) {
					o = 2;
				}

				if (Block.BLOCKS_OPAQUE[k] && !Block.BLOCKS_OPAQUE[l]) {
					o = 5;
				}

				if (Block.BLOCKS_OPAQUE[l] && !Block.BLOCKS_OPAQUE[k]) {
					o = 4;
				}

				return side == o ? this.textureId + 1 : this.textureId;
			} else if (side != 4 && side != 5) {
				int n = 0;
				if (k == this.id) {
					n = -1;
				}

				int q = blockView.getBlockId(k == this.id ? x - 1 : x + 1, y, z - 1);
				int s = blockView.getBlockId(k == this.id ? x - 1 : x + 1, y, z + 1);
				if (side == 3) {
					n = -1 - n;
				}

				int u = 3;
				if ((Block.BLOCKS_OPAQUE[i] || Block.BLOCKS_OPAQUE[q]) && !Block.BLOCKS_OPAQUE[j] && !Block.BLOCKS_OPAQUE[s]) {
					u = 3;
				}

				if ((Block.BLOCKS_OPAQUE[j] || Block.BLOCKS_OPAQUE[s]) && !Block.BLOCKS_OPAQUE[i] && !Block.BLOCKS_OPAQUE[q]) {
					u = 2;
				}

				return (side == u ? this.textureId + 16 : this.textureId + 32) + n;
			} else {
				return this.textureId;
			}
		} else if (side != 2 && side != 3) {
			int m = 0;
			if (i == this.id) {
				m = -1;
			}

			int p = blockView.getBlockId(x - 1, y, i == this.id ? z - 1 : z + 1);
			int r = blockView.getBlockId(x + 1, y, i == this.id ? z - 1 : z + 1);
			if (side == 4) {
				m = -1 - m;
			}

			int t = 5;
			if ((Block.BLOCKS_OPAQUE[k] || Block.BLOCKS_OPAQUE[p]) && !Block.BLOCKS_OPAQUE[l] && !Block.BLOCKS_OPAQUE[r]) {
				t = 5;
			}

			if ((Block.BLOCKS_OPAQUE[l] || Block.BLOCKS_OPAQUE[r]) && !Block.BLOCKS_OPAQUE[k] && !Block.BLOCKS_OPAQUE[p]) {
				t = 4;
			}

			return (side == t ? this.textureId + 16 : this.textureId + 32) + m;
		} else {
			return this.textureId;
		}
	}

	@Override
	public int getTexture(int side) {
		if (side == 1) {
			return this.textureId - 1;
		} else if (side == 0) {
			return this.textureId - 1;
		} else {
			return side == 3 ? this.textureId + 1 : this.textureId;
		}
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		int i = 0;
		if (world.getBlockId(x - 1, y, z) == this.id) {
			i++;
		}

		if (world.getBlockId(x + 1, y, z) == this.id) {
			i++;
		}

		if (world.getBlockId(x, y, z - 1) == this.id) {
			i++;
		}

		if (world.getBlockId(x, y, z + 1) == this.id) {
			i++;
		}

		if (i > 1) {
			return false;
		} else if (this.hasNeighbor(world, x - 1, y, z)) {
			return false;
		} else if (this.hasNeighbor(world, x + 1, y, z)) {
			return false;
		} else {
			return this.hasNeighbor(world, x, y, z - 1) ? false : !this.hasNeighbor(world, x, y, z + 1);
		}
	}

	private boolean hasNeighbor(World world, int x, int y, int z) {
		if (world.getBlockId(x, y, z) != this.id) {
			return false;
		} else if (world.getBlockId(x - 1, y, z) == this.id) {
			return true;
		} else if (world.getBlockId(x + 1, y, z) == this.id) {
			return true;
		} else {
			return world.getBlockId(x, y, z - 1) == this.id ? true : world.getBlockId(x, y, z + 1) == this.id;
		}
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		ChestBlockEntity chestBlockEntity = (ChestBlockEntity)world.getBlockEntity(x, y, z);

		for (int i6 = 0; i6 < chestBlockEntity.size(); i6++) {
			ItemStack itemStack = chestBlockEntity.getStack(i6);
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

		super.onBreak(world, x, y, z);
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		ChestBlockEntity chestBlockEntity = (ChestBlockEntity)world.getBlockEntity(x, y, z);
		if (world.shouldSuffocate(x, y + 1, z)) {
			return true;
		}

		if (world.getBlockId(x - 1, y, z) == this.id && world.shouldSuffocate(x - 1, y + 1, z)) {
			return true;
		}

		if (world.getBlockId(x + 1, y, z) == this.id && world.shouldSuffocate(x + 1, y + 1, z)) {
			return true;
		}

		if (world.getBlockId(x, y, z - 1) == this.id && world.shouldSuffocate(x, y + 1, z - 1)) {
			return true;
		}

		if (world.getBlockId(x, y, z + 1) == this.id && world.shouldSuffocate(x, y + 1, z + 1)) {
			return true;
		}

		if (world.getBlockId(x - 1, y, z) == this.id) {
			chestBlockEntity = new DoubleInventory("Large chest", (ChestBlockEntity)world.getBlockEntity(x - 1, y, z), chestBlockEntity);
		}

		if (world.getBlockId(x + 1, y, z) == this.id) {
			chestBlockEntity = new DoubleInventory("Large chest", chestBlockEntity, (ChestBlockEntity)world.getBlockEntity(x + 1, y, z));
		}

		if (world.getBlockId(x, y, z - 1) == this.id) {
			chestBlockEntity = new DoubleInventory("Large chest", (ChestBlockEntity)world.getBlockEntity(x, y, z - 1), chestBlockEntity);
		}

		if (world.getBlockId(x, y, z + 1) == this.id) {
			chestBlockEntity = new DoubleInventory("Large chest", chestBlockEntity, (ChestBlockEntity)world.getBlockEntity(x, y, z + 1));
		}

		if (world.isRemote) {
			return true;
		}

		player.openChestScreen(chestBlockEntity);
		return true;
	}

	@Override
	protected BlockEntity createBlockEntity() {
		return new ChestBlockEntity();
	}
}
