package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.client.color.world.FoliageColors;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stat.Stats;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class LeavesBlock extends TransparentBlock {
	private int spriteIndex;
	int[] decayRegion;

	protected LeavesBlock(int id, int textureId) {
		super(id, textureId, Material.LEAVES, false);
		this.spriteIndex = textureId;
		this.setTickRandomly(true);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getColor(int meta) {
		if ((meta & 1) == 1) {
			return FoliageColors.getSpruceColor();
		} else {
			return (meta & 2) == 2 ? FoliageColors.getBirchColor() : FoliageColors.getDefaultColor();
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getColorMultiplier(BlockView blockView, int x, int y, int z) {
		int i = blockView.getBlockMeta(x, y, z);
		if ((i & 1) == 1) {
			return FoliageColors.getSpruceColor();
		}

		if ((i & 2) == 2) {
			return FoliageColors.getBirchColor();
		}

		blockView.getBiomeSource().getBiomesInArea(x, z, 1, 1);
		double d = blockView.getBiomeSource().temperatureMap[0];
		double e = blockView.getBiomeSource().downfallMap[0];
		return FoliageColors.getColor(d, e);
	}

	@Override
	public void onBreak(World world, int x, int y, int z) {
		int i = 1;
		int j = i + 1;
		if (world.isRegionLoaded(x - j, y - j, z - j, x + j, y + j, z + j)) {
			for (int k = -i; k <= i; k++) {
				for (int l = -i; l <= i; l++) {
					for (int m = -i; m <= i; m++) {
						int n = world.getBlockId(x + k, y + l, z + m);
						if (n == Block.LEAVES.id) {
							int o = world.getBlockMeta(x + k, y + l, z + m);
							world.setBlockMetaWithoutNotifyingNeighbors(x + k, y + l, z + m, o | 8);
						}
					}
				}
			}
		}
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		if (!world.isRemote) {
			int i = world.getBlockMeta(x, y, z);
			if ((i & 8) != 0) {
				int j = 4;
				int k = j + 1;
				int l = 32;
				int m = l * l;
				int n = l / 2;
				if (this.decayRegion == null) {
					this.decayRegion = new int[l * l * l];
				}

				if (world.isRegionLoaded(x - k, y - k, z - k, x + k, y + k, z + k)) {
					for (int o = -j; o <= j; o++) {
						for (int q = -j; q <= j; q++) {
							for (int s = -j; s <= j; s++) {
								int u = world.getBlockId(x + o, y + q, z + s);
								if (u == Block.LOG.id) {
									this.decayRegion[(o + n) * m + (q + n) * l + s + n] = 0;
								} else if (u == Block.LEAVES.id) {
									this.decayRegion[(o + n) * m + (q + n) * l + s + n] = -2;
								} else {
									this.decayRegion[(o + n) * m + (q + n) * l + s + n] = -1;
								}
							}
						}
					}

					for (int var16 = 1; var16 <= 4; var16++) {
						for (int r = -j; r <= j; r++) {
							for (int t = -j; t <= j; t++) {
								for (int v = -j; v <= j; v++) {
									if (this.decayRegion[(r + n) * m + (t + n) * l + v + n] == var16 - 1) {
										if (this.decayRegion[(r + n - 1) * m + (t + n) * l + v + n] == -2) {
											this.decayRegion[(r + n - 1) * m + (t + n) * l + v + n] = var16;
										}

										if (this.decayRegion[(r + n + 1) * m + (t + n) * l + v + n] == -2) {
											this.decayRegion[(r + n + 1) * m + (t + n) * l + v + n] = var16;
										}

										if (this.decayRegion[(r + n) * m + (t + n - 1) * l + v + n] == -2) {
											this.decayRegion[(r + n) * m + (t + n - 1) * l + v + n] = var16;
										}

										if (this.decayRegion[(r + n) * m + (t + n + 1) * l + v + n] == -2) {
											this.decayRegion[(r + n) * m + (t + n + 1) * l + v + n] = var16;
										}

										if (this.decayRegion[(r + n) * m + (t + n) * l + (v + n - 1)] == -2) {
											this.decayRegion[(r + n) * m + (t + n) * l + (v + n - 1)] = var16;
										}

										if (this.decayRegion[(r + n) * m + (t + n) * l + v + n + 1] == -2) {
											this.decayRegion[(r + n) * m + (t + n) * l + v + n + 1] = var16;
										}
									}
								}
							}
						}
					}
				}

				int p = this.decayRegion[n * m + n * l + n];
				if (p >= 0) {
					world.setBlockMetaWithoutNotifyingNeighbors(x, y, z, i & -9);
				} else {
					this.breakLeaves(world, x, y, z);
				}
			}
		}
	}

	private void breakLeaves(World world, int x, int y, int z) {
		this.dropStacks(world, x, y, z, world.getBlockMeta(x, y, z));
		world.setBlock(x, y, z, 0);
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return random.nextInt(20) == 0 ? 1 : 0;
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return Block.SAPLING.id;
	}

	@Override
	public void afterBreak(World world, PlayerEntity playerEntity, int x, int y, int z, int meta) {
		if (!world.isRemote && playerEntity.getHand() != null && playerEntity.getHand().itemId == Item.SHEARS.id) {
			playerEntity.increaseStat(Stats.MINE_BLOCK[this.id], 1);
			this.dropStack(world, x, y, z, new ItemStack(Block.LEAVES.id, 1, meta & 3));
		} else {
			super.afterBreak(world, playerEntity, x, y, z, meta);
		}
	}

	@Override
	protected int getDroppedItemMeta(int blockMeta) {
		return blockMeta & 3;
	}

	@Override
	public boolean isOpaque() {
		return !this.renderSides;
	}

	@Override
	public int getTexture(int side, int meta) {
		return (meta & 3) == 1 ? this.textureId + 80 : this.textureId;
	}

	@Environment(EnvType.CLIENT)
	public void setFancyGraphics(boolean bl) {
		this.renderSides = (boolean)bl;
		this.textureId = this.spriteIndex + (bl ? 0 : 1);
	}

	@Override
	public void onSteppedOn(World world, int x, int y, int z, Entity entity) {
		super.onSteppedOn(world, x, y, z, entity);
	}
}
