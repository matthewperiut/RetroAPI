package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class DispenserBlock extends BlockWithEntity {
	private Random random = new Random();

	protected DispenserBlock(int id) {
		super(id, Material.STONE);
		this.textureId = 45;
	}

	@Override
	public int getTickRate() {
		return 4;
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Block.DISPENSER.id;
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
		}

		if (side == 0) {
			return this.textureId + 17;
		}

		int i = blockView.getBlockMeta(x, y, z);
		return side != i ? this.textureId : this.textureId + 1;
	}

	@Override
	public int getTexture(int side) {
		if (side == 1) {
			return this.textureId + 17;
		} else if (side == 0) {
			return this.textureId + 17;
		} else {
			return side == 3 ? this.textureId + 1 : this.textureId;
		}
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		if (world.isRemote) {
			return true;
		}

		DispenserBlockEntity dispenserBlockEntity = (DispenserBlockEntity)world.getBlockEntity(x, y, z);
		player.openDispenserScreen(dispenserBlockEntity);
		return true;
	}

	private void dispense(World world, int x, int y, int z, Random random) {
		int i = world.getBlockMeta(x, y, z);
		byte j = 0;
		int k = 0;
		if (i == 3) {
			k = 1;
		} else if (i == 2) {
			k = -1;
		} else if (i == 5) {
			j = 1;
		} else {
			j = -1;
		}

		DispenserBlockEntity dispenserBlockEntity = (DispenserBlockEntity)world.getBlockEntity(x, y, z);
		ItemStack itemStack = dispenserBlockEntity.getItemToDispense();
		double d = x + j * 0.6 + 0.5;
		double e = y + 0.5;
		double f = z + k * 0.6 + 0.5;
		if (itemStack == null) {
			world.worldEvent(1001, x, y, z, 0);
		} else {
			if (itemStack.itemId == Item.ARROW.id) {
				ArrowEntity arrowEntity = new ArrowEntity(world, d, e, f);
				arrowEntity.setVelocity(j, 0.1F, k, 1.1F, 6.0F);
				arrowEntity.pickupAllowed = true;
				world.spawnEntity(arrowEntity);
				world.worldEvent(1002, x, y, z, 0);
			} else if (itemStack.itemId == Item.EGG.id) {
				EggEntity eggEntity = new EggEntity(world, d, e, f);
				eggEntity.setVelocity(j, 0.1F, k, 1.1F, 6.0F);
				world.spawnEntity(eggEntity);
				world.worldEvent(1002, x, y, z, 0);
			} else if (itemStack.itemId == Item.SNOWBALL.id) {
				SnowballEntity snowballEntity = new SnowballEntity(world, d, e, f);
				snowballEntity.setVelocity(j, 0.1F, k, 1.1F, 6.0F);
				world.spawnEntity(snowballEntity);
				world.worldEvent(1002, x, y, z, 0);
			} else {
				ItemEntity itemEntity = new ItemEntity(world, d, e - 0.3, f, itemStack);
				double g = random.nextDouble() * 0.1 + 0.2;
				itemEntity.velocityX = j * g;
				itemEntity.velocityY = 0.2F;
				itemEntity.velocityZ = k * g;
				itemEntity.velocityX = itemEntity.velocityX + random.nextGaussian() * 0.0075F * 6.0;
				itemEntity.velocityY = itemEntity.velocityY + random.nextGaussian() * 0.0075F * 6.0;
				itemEntity.velocityZ = itemEntity.velocityZ + random.nextGaussian() * 0.0075F * 6.0;
				world.spawnEntity(itemEntity);
				world.worldEvent(1000, x, y, z, 0);
			}

			world.worldEvent(2000, x, y, z, j + 1 + (k + 1) * 3);
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (id > 0 && Block.BLOCKS[id].canEmitRedstonePower()) {
			int i = !world.isPowered(x, y, z) && !world.isPowered(x, y + 1, z) ? 0 : 1;
			if (i != 0) {
				world.scheduleBlockUpdate(x, y, z, this.id, this.getTickRate());
			}
		}
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (world.isPowered(x, y, z) || world.isPowered(x, y + 1, z)) {
			this.dispense(world, x, y, z, random);
		}
	}

	@Override
	protected BlockEntity createBlockEntity() {
		return new DispenserBlockEntity();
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
		DispenserBlockEntity dispenserBlockEntity = (DispenserBlockEntity)world.getBlockEntity(x, y, z);

		for (int i6 = 0; i6 < dispenserBlockEntity.size(); i6++) {
			ItemStack itemStack = dispenserBlockEntity.getStack(i6);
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
}
