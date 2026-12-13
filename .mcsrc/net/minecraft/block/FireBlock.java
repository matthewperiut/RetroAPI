package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class FireBlock extends Block {
	private int[] burnChances = new int[256];
	private int[] spreadChances = new int[256];

	protected FireBlock(int id, int textureId) {
		super(id, textureId, Material.FIRE);
		this.setTickRandomly(true);
	}

	@Override
	public void init() {
		this.registerFlammableBlock(Block.PLANKS.id, 5, 20);
		this.registerFlammableBlock(Block.FENCE.id, 5, 20);
		this.registerFlammableBlock(Block.WOODEN_STAIRS.id, 5, 20);
		this.registerFlammableBlock(Block.LOG.id, 5, 5);
		this.registerFlammableBlock(Block.LEAVES.id, 30, 60);
		this.registerFlammableBlock(Block.BOOKSHELF.id, 30, 20);
		this.registerFlammableBlock(Block.TNT.id, 15, 100);
		this.registerFlammableBlock(Block.GRASS.id, 60, 100);
		this.registerFlammableBlock(Block.WOOL.id, 30, 60);
	}

	private void registerFlammableBlock(int block, int burnChance, int spreadChance) {
		this.burnChances[block] = burnChance;
		this.spreadChances[block] = spreadChance;
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return null;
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
		return 3;
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 0;
	}

	@Override
	public int getTickRate() {
		return 40;
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		int i = world.getBlockId(x, y - 1, z) == Block.NETHERRACK.id ? 1 : 0;
		if (!this.canPlaceAt(world, x, y, z)) {
			world.setBlock(x, y, z, 0);
		}

		if (i != 0
			|| !world.isRaining()
			|| !world.isRaining(x, y, z)
				&& !world.isRaining(x - 1, y, z)
				&& !world.isRaining(x + 1, y, z)
				&& !world.isRaining(x, y, z - 1)
				&& !world.isRaining(x, y, z + 1)) {
			int j = world.getBlockMeta(x, y, z);
			if (j < 15) {
				world.setBlockMetaWithoutNotifyingNeighbors(x, y, z, j + random.nextInt(3) / 2);
			}

			world.scheduleBlockUpdate(x, y, z, this.id, this.getTickRate());
			if (i == 0 && !this.areBlocksAroundFlammable(world, x, y, z)) {
				if (!world.shouldSuffocate(x, y - 1, z) || j > 3) {
					world.setBlock(x, y, z, 0);
				}
			} else if (i == 0 && !this.isFlammable(world, x, y - 1, z) && j == 15 && random.nextInt(4) == 0) {
				world.setBlock(x, y, z, 0);
			} else {
				this.trySpreadingFire(world, x + 1, y, z, 300, random, j);
				this.trySpreadingFire(world, x - 1, y, z, 300, random, j);
				this.trySpreadingFire(world, x, y - 1, z, 250, random, j);
				this.trySpreadingFire(world, x, y + 1, z, 250, random, j);
				this.trySpreadingFire(world, x, y, z - 1, 300, random, j);
				this.trySpreadingFire(world, x, y, z + 1, 300, random, j);

				for (int k = x - 1; k <= x + 1; k++) {
					for (int l = z - 1; l <= z + 1; l++) {
						for (int m = y - 1; m <= y + 4; m++) {
							if (k != x || m != y || l != z) {
								int n = 100;
								if (m > y + 1) {
									n += (m - (y + 1)) * 100;
								}

								int o = this.getBurnChance(world, k, m, l);
								if (o > 0) {
									int p = (o + 40) / (j + 30);
									if (p > 0
										&& random.nextInt(n) <= p
										&& (!world.isRaining() || !world.isRaining(k, m, l))
										&& !world.isRaining(k - 1, m, z)
										&& !world.isRaining(k + 1, m, l)
										&& !world.isRaining(k, m, l - 1)
										&& !world.isRaining(k, m, l + 1)) {
										int q = j + random.nextInt(5) / 4;
										if (q > 15) {
											q = 15;
										}

										world.setBlock(k, m, l, this.id, q);
									}
								}
							}
						}
					}
				}
			}
		} else {
			world.setBlock(x, y, z, 0);
		}
	}

	private void trySpreadingFire(World world, int x, int y, int z, int spreadFactor, Random random, int currentAge) {
		int i = this.spreadChances[world.getBlockId(x, y, z)];
		if (random.nextInt(spreadFactor) < i) {
			int j = world.getBlockId(x, y, z) == Block.TNT.id ? 1 : 0;
			if (random.nextInt(currentAge + 10) < 5 && !world.isRaining(x, y, z)) {
				int k = currentAge + random.nextInt(5) / 4;
				if (k > 15) {
					k = 15;
				}

				world.setBlock(x, y, z, this.id, k);
			} else {
				world.setBlock(x, y, z, 0);
			}

			if (j != 0) {
				Block.TNT.onMetadataChange(world, x, y, z, 1);
			}
		}
	}

	private boolean areBlocksAroundFlammable(World world, int x, int y, int z) {
		if (this.isFlammable(world, x + 1, y, z)) {
			return true;
		} else if (this.isFlammable(world, x - 1, y, z)) {
			return true;
		} else if (this.isFlammable(world, x, y - 1, z)) {
			return true;
		} else if (this.isFlammable(world, x, y + 1, z)) {
			return true;
		} else {
			return this.isFlammable(world, x, y, z - 1) ? true : this.isFlammable(world, x, y, z + 1);
		}
	}

	private int getBurnChance(World world, int x, int y, int z) {
		int i = 0;
		if (!world.isAir(x, y, z)) {
			return 0;
		}

		i = this.getBurnChance(world, x + 1, y, z, i);
		i = this.getBurnChance(world, x - 1, y, z, i);
		i = this.getBurnChance(world, x, y - 1, z, i);
		i = this.getBurnChance(world, x, y + 1, z, i);
		i = this.getBurnChance(world, x, y, z - 1, i);
		return this.getBurnChance(world, x, y, z + 1, i);
	}

	@Override
	public boolean hasCollision() {
		return false;
	}

	public boolean isFlammable(BlockView blockView, int x, int y, int z) {
		return this.burnChances[blockView.getBlockId(x, y, z)] > 0;
	}

	public int getBurnChance(World world, int x, int y, int z, int currentChance) {
		int i = this.burnChances[world.getBlockId(x, y, z)];
		return i > currentChance ? i : currentChance;
	}

	@Override
	public boolean canPlaceAt(World world, int x, int y, int z) {
		return world.shouldSuffocate(x, y - 1, z) || this.areBlocksAroundFlammable(world, x, y, z);
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (!world.shouldSuffocate(x, y - 1, z) && !this.areBlocksAroundFlammable(world, x, y, z)) {
			world.setBlock(x, y, z, 0);
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		if (world.getBlockId(x, y - 1, z) != Block.OBSIDIAN.id || !Block.NETHER_PORTAL.create(world, x, y, z)) {
			if (!world.shouldSuffocate(x, y - 1, z) && !this.areBlocksAroundFlammable(world, x, y, z)) {
				world.setBlock(x, y, z, 0);
			} else {
				world.scheduleBlockUpdate(x, y, z, this.id, this.getTickRate());
			}
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void randomDisplayTick(World world, int x, int y, int z, Random random) {
		if (random.nextInt(24) == 0) {
			world.playSound(x + 0.5F, y + 0.5F, z + 0.5F, "fire.fire", 1.0F + random.nextFloat(), random.nextFloat() * 0.7F + 0.3F);
		}

		if (!world.shouldSuffocate(x, y - 1, z) && !Block.FIRE.isFlammable(world, x, y - 1, z)) {
			if (Block.FIRE.isFlammable(world, x - 1, y, z)) {
				for (int j7 = 0; j7 < 2; j7++) {
					float g = x + random.nextFloat() * 0.1F;
					float m19 = y + random.nextFloat();
					float s = z + random.nextFloat();
					world.addParticle("largesmoke", g, m19, s, 0.0, 0.0, 0.0);
				}
			}

			if (Block.FIRE.isFlammable(world, x + 1, y, z)) {
				for (int k8 = 0; k8 < 2; k8++) {
					float h = x + 1 - random.nextFloat() * 0.1F;
					float n20 = y + random.nextFloat();
					float t = z + random.nextFloat();
					world.addParticle("largesmoke", h, n20, t, 0.0, 0.0, 0.0);
				}
			}

			if (Block.FIRE.isFlammable(world, x, y, z - 1)) {
				for (int l9 = 0; l9 < 2; l9++) {
					float i15 = x + random.nextFloat();
					float o = y + random.nextFloat();
					float u = z + random.nextFloat() * 0.1F;
					world.addParticle("largesmoke", i15, o, u, 0.0, 0.0, 0.0);
				}
			}

			if (Block.FIRE.isFlammable(world, x, y, z + 1)) {
				for (int m10 = 0; m10 < 2; m10++) {
					float j16 = x + random.nextFloat();
					float p = y + random.nextFloat();
					float v = z + 1 - random.nextFloat() * 0.1F;
					world.addParticle("largesmoke", j16, p, v, 0.0, 0.0, 0.0);
				}
			}

			if (Block.FIRE.isFlammable(world, x, y + 1, z)) {
				for (int n11 = 0; n11 < 2; n11++) {
					float k17 = x + random.nextFloat();
					float q = y + 1 - random.nextFloat() * 0.1F;
					float w = z + random.nextFloat();
					world.addParticle("largesmoke", k17, q, w, 0.0, 0.0, 0.0);
				}
			}
		} else {
			for (int i6 = 0; i6 < 3; i6++) {
				float f = x + random.nextFloat();
				float l18 = y + random.nextFloat() * 0.5F + 0.5F;
				float r = z + random.nextFloat();
				world.addParticle("largesmoke", f, l18, r, 0.0, 0.0, 0.0);
			}
		}
	}
}
