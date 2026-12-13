package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.SleepAttemptResult;
import net.minecraft.item.Item;
import net.minecraft.util.math.Facings;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class BedBlock extends Block {
	public static final int[][] BED_OFFSETS = new int[][]{{0, 1}, {-1, 0}, {0, -1}, {1, 0}};

	public BedBlock(int id) {
		super(id, 134, Material.WOOL);
		this.setDefaultShape();
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		if (world.isRemote) {
			return true;
		}

		int i = world.getBlockMeta(x, y, z);
		if (!isHeadOfBed(i)) {
			int j = getDirection(i);
			x += BED_OFFSETS[j][0];
			z += BED_OFFSETS[j][1];
			if (world.getBlockId(x, y, z) != this.id) {
				return true;
			}

			i = world.getBlockMeta(x, y, z);
		}

		if (!world.dimension.hasWorldSpawn()) {
			double d = x + 0.5;
			double e = y + 0.5;
			double f = z + 0.5;
			world.setBlock(x, y, z, 0);
			int k = getDirection(i);
			x += BED_OFFSETS[k][0];
			z += BED_OFFSETS[k][1];
			if (world.getBlockId(x, y, z) == this.id) {
				world.setBlock(x, y, z, 0);
				d = (d + x + 0.5) / 2.0;
				e = (e + y + 0.5) / 2.0;
				f = (f + z + 0.5) / 2.0;
			}

			world.createExplosion(null, x + 0.5F, y + 0.5F, z + 0.5F, 5.0F, true);
			return true;
		} else {
			if (isOccupied(i)) {
				Object object = null;

				for (PlayerEntity playerEntity14 : world.players) {
					if (playerEntity14.isSleeping()) {
						Vec3i vec3i = playerEntity14.sleepingPos;
						if (vec3i.x == x && vec3i.y == y && vec3i.z == z) {
							object = playerEntity14;
						}
					}
				}

				if (object != null) {
					player.sendMessage("tile.bed.occupied");
					return true;
				}

				updateState(world, x, y, z, false);
			}

			SleepAttemptResult sleepAttemptResult = player.trySleep(x, y, z);
			if (sleepAttemptResult == SleepAttemptResult.OK) {
				updateState(world, x, y, z, true);
				return true;
			}

			if (sleepAttemptResult == SleepAttemptResult.NOT_POSSIBLE_NOW) {
				player.sendMessage("tile.bed.noSleep");
			}

			return true;
		}
	}

	@Override
	public int getTexture(int side, int meta) {
		if (side == 0) {
			return Block.PLANKS.textureId;
		}

		int i = getDirection(meta);
		int j = Facings.BED_FACINGS[i][side];
		if (isHeadOfBed(meta)) {
			if (j == 2) {
				return this.textureId + 2 + 16;
			} else {
				return j != 5 && j != 4 ? this.textureId + 1 : this.textureId + 1 + 16;
			}
		} else if (j == 3) {
			return this.textureId - 1 + 16;
		} else {
			return j != 5 && j != 4 ? this.textureId : this.textureId + 16;
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 14;
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		this.setDefaultShape();
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		int i = world.getBlockMeta(x, y, z);
		int j = getDirection(i);
		if (isHeadOfBed(i)) {
			if (world.getBlockId(x - BED_OFFSETS[j][0], y, z - BED_OFFSETS[j][1]) != this.id) {
				world.setBlock(x, y, z, 0);
			}
		} else if (world.getBlockId(x + BED_OFFSETS[j][0], y, z + BED_OFFSETS[j][1]) != this.id) {
			world.setBlock(x, y, z, 0);
			if (!world.isRemote) {
				this.dropStacks(world, x, y, z, i);
			}
		}
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return isHeadOfBed(blockMeta) ? 0 : Item.BED.id;
	}

	private void setDefaultShape() {
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.5625F, 1.0F);
	}

	public static int getDirection(int meta) {
		return meta & 3;
	}

	public static boolean isHeadOfBed(int meta) {
		return (meta & 8) != 0;
	}

	public static boolean isOccupied(int meta) {
		return (meta & 4) != 0;
	}

	public static void updateState(World world, int x, int y, int z, boolean occupied) {
		int i = world.getBlockMeta(x, y, z);
		if (occupied) {
			i |= 4;
		} else {
			i &= -5;
		}

		world.setBlockMeta(x, y, z, i);
	}

	public static Vec3i findWakeUpPosition(World world, int x, int y, int z, int skip) {
		int i = world.getBlockMeta(x, y, z);
		int j = getDirection(i);

		for (int k = 0; k <= 1; k++) {
			int l = x - BED_OFFSETS[j][0] * k - 1;
			int m = z - BED_OFFSETS[j][1] * k - 1;
			int n = l + 2;
			int o = m + 2;

			for (int p = l; p <= n; p++) {
				for (int q = m; q <= o; q++) {
					if (world.shouldSuffocate(p, y - 1, q) && world.isAir(p, y, q) && world.isAir(p, y + 1, q)) {
						if (skip <= 0) {
							return new Vec3i(p, y, q);
						}

						skip--;
					}
				}
			}
		}

		return null;
	}

	@Override
	public void dropStacks(World world, int x, int y, int z, int meta, float luck) {
		if (!isHeadOfBed(meta)) {
			super.dropStacks(world, x, y, z, meta, luck);
		}
	}

	@Override
	public int getPistonBehavior() {
		return 1;
	}
}
