package net.minecraft.item;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.CropBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.WoolBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class DyeItem extends Item {
	public static final String[] names = new String[]{
		"black", "red", "green", "brown", "blue", "purple", "cyan", "silver", "gray", "pink", "lime", "yellow", "lightBlue", "magenta", "orange", "white"
	};
	public static final int[] colors = new int[]{
		1973019, 11743532, 3887386, 5320730, 2437522, 8073150, 2651799, 2651799, 4408131, 14188952, 4312372, 14602026, 6719955, 12801229, 15435844, 15790320
	};

	public DyeItem(int i) {
		super(i);
		this.setHasSubtypes(true);
		this.setMaxDamage(0);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getTextureId(int damage) {
		int i = damage;
		return this.textureId + i % 8 * 16 + i / 8;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public String getTranslationKey(ItemStack stack) {
		return super.getTranslationKey() + "." + names[stack.getDamage()];
	}

	@Override
	public boolean useOnBlock(ItemStack stack, PlayerEntity user, World world, int x, int y, int z, int side) {
		if (stack.getDamage() == 15) {
			int i = world.getBlockId(x, y, z);
			if (i == Block.SAPLING.id) {
				if (!world.isRemote) {
					((SaplingBlock)Block.SAPLING).generate(world, x, y, z, world.random);
					stack.count--;
				}

				return true;
			}

			if (i == Block.WHEAT.id) {
				if (!world.isRemote) {
					((CropBlock)Block.WHEAT).applyFullGrowth(world, x, y, z);
					stack.count--;
				}

				return true;
			}

			if (i == Block.GRASS_BLOCK.id) {
				if (!world.isRemote) {
					stack.count--;

					label53:
					for (int j = 0; j < 128; j++) {
						int k = x;
						int l = y + 1;
						int m = z;

						for (int n = 0; n < j / 16; n++) {
							k += random.nextInt(3) - 1;
							l += (random.nextInt(3) - 1) * random.nextInt(3) / 2;
							m += random.nextInt(3) - 1;
							if (world.getBlockId(k, l - 1, m) != Block.GRASS_BLOCK.id || world.shouldSuffocate(k, l, m)) {
								continue label53;
							}
						}

						if (world.getBlockId(k, l, m) == 0) {
							if (random.nextInt(10) != 0) {
								world.setBlock(k, l, m, Block.GRASS.id, 1);
							} else if (random.nextInt(3) != 0) {
								world.setBlock(k, l, m, Block.DANDELION.id);
							} else {
								world.setBlock(k, l, m, Block.ROSE.id);
							}
						}
					}
				}

				return true;
			}
		}

		return false;
	}

	@Override
	public void useOnEntity(ItemStack stack, LivingEntity entity) {
		if (entity instanceof SheepEntity) {
			SheepEntity sheepEntity = (SheepEntity)entity;
			int i = WoolBlock.getBlockMeta(stack.getDamage());
			if (!sheepEntity.isSheared() && sheepEntity.getColor() != i) {
				sheepEntity.setColor(i);
				stack.count--;
			}
		}
	}
}
