package net.minecraft.block;

import java.util.ArrayList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.PistonBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class PistonBlock extends Block {
	private boolean sticky;
	private boolean deaf;

	public PistonBlock(int id, int textureId, boolean sticky) {
		super(id, textureId, Material.PISTON);
		this.sticky = (boolean)sticky;
		this.setSoundGroup(STONE_SOUND_GROUP);
		this.setHardness(0.5F);
	}

	@Environment(EnvType.CLIENT)
	public int getTopTexture() {
		return this.sticky ? 106 : 107;
	}

	@Override
	public int getTexture(int side, int meta) {
		int i = getFacing(meta);
		if (i > 5) {
			return this.textureId;
		} else if (side == i) {
			return !isExtended(meta) && !(this.minX > 0.0) && !(this.minY > 0.0) && !(this.minZ > 0.0) && !(this.maxX < 1.0) && !(this.maxY < 1.0) && !(this.maxZ < 1.0)
				? this.textureId
				: 110;
		} else {
			return side == PistonConstants.TEXTURE_SIDES[i] ? 109 : 108;
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 16;
	}

	@Override
	public boolean isOpaque() {
		return false;
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		return false;
	}

	@Override
	public void onPlaced(World world, int x, int y, int z, LivingEntity placer) {
		int i = getFacingForPlacement(world, x, y, z, (PlayerEntity)placer);
		world.setBlockMeta(x, y, z, i);
		if (!world.isRemote) {
			this.checkExtended(world, x, y, z);
		}
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (!world.isRemote && !this.deaf) {
			this.checkExtended(world, x, y, z);
		}
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		if (!world.isRemote && world.getBlockEntity(x, y, z) == null) {
			this.checkExtended(world, x, y, z);
		}
	}

	private void checkExtended(World world, int x, int y, int z) {
		int i = world.getBlockMeta(x, y, z);
		int j = getFacing(i);
		int k = this.shouldExtend(world, x, y, z, j);
		if (i != 7) {
			if (k != 0 && !isExtended(i)) {
				if (canExtend(world, x, y, z, j)) {
					world.setBlockMetaWithoutNotifyingNeighbors(x, y, z, j | 8);
					world.playNoteBlockActionAt(x, y, z, 0, j);
				}
			} else if (k == 0 && isExtended(i)) {
				world.setBlockMetaWithoutNotifyingNeighbors(x, y, z, j);
				world.playNoteBlockActionAt(x, y, z, 1, j);
			}
		}
	}

	private boolean shouldExtend(World world, int x, int y, int z, int facing) {
		if (facing != 0 && world.isPoweringSide(x, y - 1, z, 0)) {
			return true;
		} else if (facing != 1 && world.isPoweringSide(x, y + 1, z, 1)) {
			return true;
		} else if (facing != 2 && world.isPoweringSide(x, y, z - 1, 2)) {
			return true;
		} else if (facing != 3 && world.isPoweringSide(x, y, z + 1, 3)) {
			return true;
		} else if (facing != 5 && world.isPoweringSide(x + 1, y, z, 5)) {
			return true;
		} else if (facing != 4 && world.isPoweringSide(x - 1, y, z, 4)) {
			return true;
		} else if (world.isPoweringSide(x, y, z, 0)) {
			return true;
		} else if (world.isPoweringSide(x, y + 2, z, 1)) {
			return true;
		} else if (world.isPoweringSide(x, y + 1, z - 1, 2)) {
			return true;
		} else if (world.isPoweringSide(x, y + 1, z + 1, 3)) {
			return true;
		} else {
			return world.isPoweringSide(x - 1, y + 1, z, 4) ? true : world.isPoweringSide(x + 1, y + 1, z, 5);
		}
	}

	@Override
	public void onBlockAction(World world, int x, int y, int z, int data1, int data2) {
		this.deaf = true;
		int i = data2;
		if (data1 == 0) {
			if (this.push(world, x, y, z, i)) {
				world.setBlockMeta(x, y, z, i | 8);
				world.playSound(x + 0.5, y + 0.5, z + 0.5, "tile.piston.out", 0.5F, world.random.nextFloat() * 0.25F + 0.6F);
			}
		} else if (data1 == 1) {
			BlockEntity blockEntity8 = world.getBlockEntity(
				x + PistonConstants.HEAD_OFFSET_X[i], y + PistonConstants.HEAD_OFFSET_Y[i], z + PistonConstants.HEAD_OFFSET_Z[i]
			);
			if (blockEntity8 != null && blockEntity8 instanceof PistonBlockEntity) {
				((PistonBlockEntity)blockEntity8).finish();
			}

			world.setBlockWithoutNotifyingNeighbors(x, y, z, Block.MOVING_PISTON.id, i);
			world.setBlockEntity(x, y, z, PistonExtensionBlock.createPistonBlockEntity(this.id, i, i, false, true));
			if (this.sticky) {
				int j = x + PistonConstants.HEAD_OFFSET_X[i] * 2;
				int k = y + PistonConstants.HEAD_OFFSET_Y[i] * 2;
				int l = z + PistonConstants.HEAD_OFFSET_Z[i] * 2;
				int m = world.getBlockId(j, k, l);
				int n = world.getBlockMeta(j, k, l);
				int o = 0;
				if (m == Block.MOVING_PISTON.id) {
					BlockEntity blockEntity15 = world.getBlockEntity(j, k, l);
					if (blockEntity15 != null && blockEntity15 instanceof PistonBlockEntity) {
						PistonBlockEntity pistonBlockEntity = (PistonBlockEntity)blockEntity15;
						if (pistonBlockEntity.getFacing() == i && pistonBlockEntity.isExtending()) {
							pistonBlockEntity.finish();
							m = pistonBlockEntity.getPushedBlockId();
							n = pistonBlockEntity.getPushedBlockData();
							o = 1;
						}
					}
				}

				if (o != 0
					|| m <= 0
					|| !canMoveBlock(m, world, j, k, l, false)
					|| Block.BLOCKS[m].getPistonBehavior() != 0 && m != Block.PISTON.id && m != Block.STICKY_PISTON.id) {
					if (o == 0) {
						this.deaf = false;
						world.setBlock(x + PistonConstants.HEAD_OFFSET_X[i], y + PistonConstants.HEAD_OFFSET_Y[i], z + PistonConstants.HEAD_OFFSET_Z[i], 0);
						this.deaf = true;
					}
				} else {
					this.deaf = false;
					world.setBlock(j, k, l, 0);
					this.deaf = true;
					x += PistonConstants.HEAD_OFFSET_X[i];
					y += PistonConstants.HEAD_OFFSET_Y[i];
					z += PistonConstants.HEAD_OFFSET_Z[i];
					world.setBlockWithoutNotifyingNeighbors(x, y, z, Block.MOVING_PISTON.id, n);
					world.setBlockEntity(x, y, z, PistonExtensionBlock.createPistonBlockEntity(m, n, i, false, false));
				}
			} else {
				this.deaf = false;
				world.setBlock(x + PistonConstants.HEAD_OFFSET_X[i], y + PistonConstants.HEAD_OFFSET_Y[i], z + PistonConstants.HEAD_OFFSET_Z[i], 0);
				this.deaf = true;
			}

			world.playSound(x + 0.5, y + 0.5, z + 0.5, "tile.piston.in", 0.5F, world.random.nextFloat() * 0.15F + 0.6F);
		}

		this.deaf = false;
	}

	@Override
	public void updateBoundingBox(BlockView blockView, int x, int y, int z) {
		int i = blockView.getBlockMeta(x, y, z);
		if (isExtended(i)) {
			switch (getFacing(i)) {
				case 0:
					this.setBoundingBox(0.0F, 0.25F, 0.0F, 1.0F, 1.0F, 1.0F);
					break;
				case 1:
					this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.75F, 1.0F);
					break;
				case 2:
					this.setBoundingBox(0.0F, 0.0F, 0.25F, 1.0F, 1.0F, 1.0F);
					break;
				case 3:
					this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.75F);
					break;
				case 4:
					this.setBoundingBox(0.25F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
					break;
				case 5:
					this.setBoundingBox(0.0F, 0.0F, 0.0F, 0.75F, 1.0F, 1.0F);
			}
		} else {
			this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void setupRenderBoundingBox() {
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
	}

	@Override
	public void addIntersectingBoundingBox(World world, int x, int y, int z, Box box, ArrayList boxes) {
		this.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		super.addIntersectingBoundingBox(world, x, y, z, box, boxes);
	}

	@Override
	public boolean isFullCube() {
		return false;
	}

	public static int getFacing(int meta) {
		return meta & 7;
	}

	public static boolean isExtended(int meta) {
		return (meta & 8) != 0;
	}

	private static int getFacingForPlacement(World world, int x, int y, int z, PlayerEntity player) {
		if (MathHelper.abs((float)player.x - x) < 2.0F && MathHelper.abs((float)player.z - z) < 2.0F) {
			double d = player.y + 1.82 - player.standingEyeHeight;
			if (d - y > 2.0) {
				return 1;
			}

			if (y - d > 0.0) {
				return 0;
			}
		}

		int i = MathHelper.floor(player.yaw * 4.0F / 360.0F + 0.5) & 3;
		if (i == 0) {
			return 2;
		} else if (i == 1) {
			return 5;
		} else if (i == 2) {
			return 3;
		} else {
			return i == 3 ? 4 : 0;
		}
	}

	private static boolean canMoveBlock(int id, World world, int x, int y, int z, boolean allowBreaking) {
		if (id == Block.OBSIDIAN.id) {
			return false;
		}

		if (id != Block.PISTON.id && id != Block.STICKY_PISTON.id) {
			if (Block.BLOCKS[id].getHardness() == -1.0F) {
				return false;
			}

			if (Block.BLOCKS[id].getPistonBehavior() == 2) {
				return false;
			}

			if (!allowBreaking && Block.BLOCKS[id].getPistonBehavior() == 1) {
				return false;
			}
		} else if (isExtended(world.getBlockMeta(x, y, z))) {
			return false;
		}

		BlockEntity blockEntity = world.getBlockEntity(x, y, z);
		return blockEntity == null;
	}

	private static boolean canExtend(World world, int x, int y, int z, int dir) {
		int i = x + PistonConstants.HEAD_OFFSET_X[dir];
		int j = y + PistonConstants.HEAD_OFFSET_Y[dir];
		int k = z + PistonConstants.HEAD_OFFSET_Z[dir];

		for (int l = 0; l < 13; l++) {
			if (j <= 0 || j >= 127) {
				return false;
			}

			int m = world.getBlockId(i, j, k);
			if (m != 0) {
				if (!canMoveBlock(m, world, i, j, k, true)) {
					return false;
				}

				if (Block.BLOCKS[m].getPistonBehavior() != 1) {
					if (l == 12) {
						return false;
					}

					i += PistonConstants.HEAD_OFFSET_X[dir];
					j += PistonConstants.HEAD_OFFSET_Y[dir];
					k += PistonConstants.HEAD_OFFSET_Z[dir];
					continue;
				}
			}
			break;
		}

		return true;
	}

	private boolean push(World world, int x, int y, int z, int dir) {
		int i = x + PistonConstants.HEAD_OFFSET_X[dir];
		int j = y + PistonConstants.HEAD_OFFSET_Y[dir];
		int k = z + PistonConstants.HEAD_OFFSET_Z[dir];
		int l = 0;

		while (l < 13) {
			if (j <= 0 || j >= 127) {
				return false;
			}

			int m = world.getBlockId(i, j, k);
			if (m == 0) {
				break;
			}

			if (!canMoveBlock(m, world, i, j, k, true)) {
				return false;
			}

			if (Block.BLOCKS[m].getPistonBehavior() != 1) {
				if (l == 12) {
					return false;
				}

				i += PistonConstants.HEAD_OFFSET_X[dir];
				j += PistonConstants.HEAD_OFFSET_Y[dir];
				k += PistonConstants.HEAD_OFFSET_Z[dir];
				l++;
			} else {
				Block.BLOCKS[m].dropStacks(world, i, j, k, world.getBlockMeta(i, j, k));
				world.setBlock(i, j, k, 0);
				break;
			}
		}

		while (i != x || j != y || k != z) {
			l = i - PistonConstants.HEAD_OFFSET_X[dir];
			int n = j - PistonConstants.HEAD_OFFSET_Y[dir];
			int o = k - PistonConstants.HEAD_OFFSET_Z[dir];
			int p = world.getBlockId(l, n, o);
			int q = world.getBlockMeta(l, n, o);
			if (p == this.id && l == x && n == y && o == z) {
				world.setBlockWithoutNotifyingNeighbors(i, j, k, Block.MOVING_PISTON.id, dir | (this.sticky ? 8 : 0));
				world.setBlockEntity(i, j, k, PistonExtensionBlock.createPistonBlockEntity(Block.PISTON_HEAD.id, dir | (this.sticky ? 8 : 0), dir, true, false));
			} else {
				world.setBlockWithoutNotifyingNeighbors(i, j, k, Block.MOVING_PISTON.id, q);
				world.setBlockEntity(i, j, k, PistonExtensionBlock.createPistonBlockEntity(p, q, dir, true, false));
			}

			i = l;
			j = n;
			k = o;
		}

		return true;
	}
}
