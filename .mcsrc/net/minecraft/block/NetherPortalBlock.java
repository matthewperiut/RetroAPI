package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class NetherPortalBlock extends TranslucentBlock {
	public NetherPortalBlock(int id, int textureId) {
		super(id, textureId, Material.NETHER_PORTAL, false);
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return null;
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		if (blockView.getBlockId(x - 1, y, z) != this.id && blockView.getBlockId(x + 1, y, z) != this.id) {
			float g = 0.125F;
			float i = 0.5F;
			this.setBoundingBox(0.5F - g, 0.0F, 0.5F - i, 0.5F + g, 1.0F, 0.5F + i);
		} else {
			float f = 0.5F;
			float h = 0.125F;
			this.setBoundingBox(0.5F - f, 0.0F, 0.5F - h, 0.5F + f, 1.0F, 0.5F + h);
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

	public boolean create(World world, int x, int y, int z) {
		int i = 0;
		int j = 0;
		if (world.getBlockId(x - 1, y, z) == Block.OBSIDIAN.id || world.getBlockId(x + 1, y, z) == Block.OBSIDIAN.id) {
			i = 1;
		}

		if (world.getBlockId(x, y, z - 1) == Block.OBSIDIAN.id || world.getBlockId(x, y, z + 1) == Block.OBSIDIAN.id) {
			j = 1;
		}

		if (i == j) {
			return false;
		}

		if (world.getBlockId(x - i, y, z - j) == 0) {
			x -= i;
			z -= j;
		}

		for (int k = -1; k <= 2; k++) {
			for (int l = -1; l <= 3; l++) {
				int n = k != -1 && k != 2 && l != -1 && l != 3 ? 0 : 1;
				if (k != -1 && k != 2 || l != -1 && l != 3) {
					int o = world.getBlockId(x + i * k, y + l, z + j * k);
					if (n != 0) {
						if (o != Block.OBSIDIAN.id) {
							return false;
						}
					} else if (o != 0 && o != Block.FIRE.id) {
						return false;
					}
				}
			}
		}

		world.pauseTicking = true;

		for (int var11 = 0; var11 < 2; var11++) {
			for (int m = 0; m < 3; m++) {
				world.setBlock(x + i * var11, y + m, z + j * var11, Block.NETHER_PORTAL.id);
			}
		}

		world.pauseTicking = false;
		return true;
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		int i = 0;
		int j = 1;
		if (world.getBlockId(x - 1, y, z) == this.id || world.getBlockId(x + 1, y, z) == this.id) {
			i = 1;
			j = 0;
		}

		int k = y;

		while (world.getBlockId(x, k - 1, z) == this.id) {
			k--;
		}

		if (world.getBlockId(x, k - 1, z) != Block.OBSIDIAN.id) {
			world.setBlock(x, y, z, 0);
		} else {
			int l = 1;

			while (l < 4 && world.getBlockId(x, k + l, z) == this.id) {
				l++;
			}

			if (l == 3 && world.getBlockId(x, k + l, z) == Block.OBSIDIAN.id) {
				int m = world.getBlockId(x - 1, y, z) != this.id && world.getBlockId(x + 1, y, z) != this.id ? 0 : 1;
				int n = world.getBlockId(x, y, z - 1) != this.id && world.getBlockId(x, y, z + 1) != this.id ? 0 : 1;
				if (m != 0 && n != 0) {
					world.setBlock(x, y, z, 0);
				} else if ((world.getBlockId(x + i, y, z + j) != Block.OBSIDIAN.id || world.getBlockId(x - i, y, z - j) != this.id)
					&& (world.getBlockId(x - i, y, z - j) != Block.OBSIDIAN.id || world.getBlockId(x + i, y, z + j) != this.id)) {
					world.setBlock(x, y, z, 0);
				}
			} else {
				world.setBlock(x, y, z, 0);
			}
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isSideVisible(BlockView blockView, int x, int y, int z, int side) {
		if (blockView.getBlockId(x, y, z) == this.id) {
			return false;
		} else {
			int i = blockView.getBlockId(x - 1, y, z) == this.id && blockView.getBlockId(x - 2, y, z) != this.id ? 1 : 0;
			int j = blockView.getBlockId(x + 1, y, z) == this.id && blockView.getBlockId(x + 2, y, z) != this.id ? 1 : 0;
			int k = blockView.getBlockId(x, y, z - 1) == this.id && blockView.getBlockId(x, y, z - 2) != this.id ? 1 : 0;
			int l = blockView.getBlockId(x, y, z + 1) == this.id && blockView.getBlockId(x, y, z + 2) != this.id ? 1 : 0;
			int m = i == 0 && j == 0 ? 0 : 1;
			int n = k == 0 && l == 0 ? 0 : 1;
			if (m != 0 && side == 4) {
				return true;
			} else if (m != 0 && side == 5) {
				return true;
			} else {
				return n != 0 && side == 2 ? true : n != 0 && side == 3;
			}
		}
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 0;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderLayer() {
		return 1;
	}

	@Override
	public void onEntityCollision(World world, int x, int y, int z, Entity entity) {
		if (entity.vehicle == null && entity.passenger == null) {
			entity.tickPortalCooldown();
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void randomDisplayTick(World world, int x, int y, int z, Random random) {
		if (random.nextInt(100) == 0) {
			world.playSound(x + 0.5, y + 0.5, z + 0.5, "portal.portal", 1.0F, random.nextFloat() * 0.4F + 0.8F);
		}

		for (int i6 = 0; i6 < 4; i6++) {
			double d = x + random.nextFloat();
			double e = y + random.nextFloat();
			double f = z + random.nextFloat();
			double g = 0.0;
			double h = 0.0;
			double i12 = 0.0;
			int j = random.nextInt(2) * 2 - 1;
			g = (random.nextFloat() - 0.5) * 0.5;
			h = (random.nextFloat() - 0.5) * 0.5;
			i12 = (random.nextFloat() - 0.5) * 0.5;
			if (world.getBlockId(x - 1, y, z) != this.id && world.getBlockId(x + 1, y, z) != this.id) {
				d = x + 0.5 + 0.25 * j;
				g = random.nextFloat() * 2.0F * j;
			} else {
				f = z + 0.5 + 0.25 * j;
				i12 = random.nextFloat() * 2.0F * j;
			}

			world.addParticle("portal", d, e, f, g, h, i12);
		}
	}
}
