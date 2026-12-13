package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public class DungeonFeature extends Feature {
	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		int i = 3;
		int j = random.nextInt(2) + 2;
		int k = random.nextInt(2) + 2;
		int l = 0;

		for (int m = x - j - 1; m <= x + j + 1; m++) {
			for (int n = y - 1; n <= y + i + 1; n++) {
				for (int q = z - k - 1; q <= z + k + 1; q++) {
					Material material = world.getMaterial(m, n, q);
					if (n == y - 1 && !material.isSolid()) {
						return false;
					}

					if (n == y + i + 1 && !material.isSolid()) {
						return false;
					}

					if ((m == x - j - 1 || m == x + j + 1 || q == z - k - 1 || q == z + k + 1) && n == y && world.isAir(m, n, q) && world.isAir(m, n + 1, q)) {
						l++;
					}
				}
			}
		}

		if (l >= 1 && l <= 5) {
			for (int var19 = x - j - 1; var19 <= x + j + 1; var19++) {
				for (int o = y + i; o >= y - 1; o--) {
					for (int r = z - k - 1; r <= z + k + 1; r++) {
						if (var19 != x - j - 1 && o != y - 1 && r != z - k - 1 && var19 != x + j + 1 && o != y + i + 1 && r != z + k + 1) {
							world.setBlock(var19, o, r, 0);
						} else if (o >= 0 && !world.getMaterial(var19, o - 1, r).isSolid()) {
							world.setBlock(var19, o, r, 0);
						} else if (world.getMaterial(var19, o, r).isSolid()) {
							if (o == y - 1 && random.nextInt(4) != 0) {
								world.setBlock(var19, o, r, Block.MOSSY_COBBLESTONE.id);
							} else {
								world.setBlock(var19, o, r, Block.COBBLESTONE.id);
							}
						}
					}
				}
			}

			for (int var20 = 0; var20 < 2; var20++) {
				for (int p = 0; p < 3; p++) {
					int s = x + random.nextInt(j * 2 + 1) - j;
					int t = y;
					int u = z + random.nextInt(k * 2 + 1) - k;
					if (world.isAir(s, t, u)) {
						int v = 0;
						if (world.getMaterial(s - 1, t, u).isSolid()) {
							v++;
						}

						if (world.getMaterial(s + 1, t, u).isSolid()) {
							v++;
						}

						if (world.getMaterial(s, t, u - 1).isSolid()) {
							v++;
						}

						if (world.getMaterial(s, t, u + 1).isSolid()) {
							v++;
						}

						if (v == 1) {
							world.setBlock(s, t, u, Block.CHEST.id);
							ChestBlockEntity chestBlockEntity = (ChestBlockEntity)world.getBlockEntity(s, t, u);

							for (int w = 0; w < 8; w++) {
								ItemStack itemStack = this.getRandomChestItem(random);
								if (itemStack != null) {
									chestBlockEntity.setStack(random.nextInt(chestBlockEntity.size()), itemStack);
								}
							}
							break;
						}
					}
				}
			}

			world.setBlock(x, y, z, Block.SPAWNER.id);
			MobSpawnerBlockEntity mobSpawnerBlockEntity = (MobSpawnerBlockEntity)world.getBlockEntity(x, y, z);
			mobSpawnerBlockEntity.setSpawnedEntityId(this.getRandomEntity(random));
			return true;
		} else {
			return false;
		}
	}

	private ItemStack getRandomChestItem(Random random) {
		int i = random.nextInt(11);
		if (i == 0) {
			return new ItemStack(Item.SADDLE);
		} else if (i == 1) {
			return new ItemStack(Item.IRON_INGOT, random.nextInt(4) + 1);
		} else if (i == 2) {
			return new ItemStack(Item.BREAD);
		} else if (i == 3) {
			return new ItemStack(Item.WHEAT, random.nextInt(4) + 1);
		} else if (i == 4) {
			return new ItemStack(Item.GUNPOWDER, random.nextInt(4) + 1);
		} else if (i == 5) {
			return new ItemStack(Item.STRING, random.nextInt(4) + 1);
		} else if (i == 6) {
			return new ItemStack(Item.BUCKET);
		} else if (i == 7 && random.nextInt(100) == 0) {
			return new ItemStack(Item.GOLDEN_APPLE);
		} else if (i == 8 && random.nextInt(2) == 0) {
			return new ItemStack(Item.REDSTONE, random.nextInt(4) + 1);
		} else if (i == 9 && random.nextInt(10) == 0) {
			return new ItemStack(Item.ITEMS[Item.RECORD_THIRTEEN.id + random.nextInt(2)]);
		} else {
			return i == 10 ? new ItemStack(Item.DYE, 1, 3) : null;
		}
	}

	private String getRandomEntity(Random random) {
		int i = random.nextInt(4);
		if (i == 0) {
			return "Skeleton";
		} else if (i == 1) {
			return "Zombie";
		} else if (i == 2) {
			return "Zombie";
		} else {
			return i == 3 ? "Spider" : "";
		}
	}
}
