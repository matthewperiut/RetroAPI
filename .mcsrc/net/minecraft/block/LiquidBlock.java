package net.minecraft.block;

import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public abstract class LiquidBlock extends Block {
	protected LiquidBlock(int i, Material material) {
		super(i, (material == Material.LAVA ? 14 : 12) * 16 + 13, material);
		float f = 0.0F;
		float g = 0.0F;
		this.setBoundingBox(0.0F + g, 0.0F + f, 0.0F + g, 1.0F + g, 1.0F + f, 1.0F + g);
		this.setTickRandomly(true);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getColorMultiplier(BlockView blockView, int x, int y, int z) {
		return 16777215;
	}

	public static float getFluidHeightFromMeta(int meta) {
		if (meta >= 8) {
			meta = 0;
		}

		return (meta + 1) / 9.0F;
	}

	@Override
	public int getTexture(int side) {
		return side != 0 && side != 1 ? this.textureId + 1 : this.textureId;
	}

	protected int getLiquidState(World world, int x, int y, int z) {
		return world.getMaterial(x, y, z) != this.material ? -1 : world.getBlockMeta(x, y, z);
	}

	protected int getLiquidDepth(BlockView blockView, int x, int y, int z) {
		if (blockView.getMaterial(x, y, z) != this.material) {
			return -1;
		}

		int i = blockView.getBlockMeta(x, y, z);
		if (i >= 8) {
			i = 0;
		}

		return i;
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
	public boolean hasCollision(int meta, boolean allowLiquids) {
		return allowLiquids && meta == 0;
	}

	@Override
	public boolean isSolidFace(BlockView blockView, int x, int y, int z, int face) {
		Material material = blockView.getMaterial(x, y, z);
		if (material == this.material) {
			return false;
		} else if (material == Material.ICE) {
			return false;
		} else {
			return face == 1 ? true : super.isSolidFace(blockView, x, y, z, face);
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public boolean isSideVisible(BlockView blockView, int x, int y, int z, int side) {
		Material material = blockView.getMaterial(x, y, z);
		if (material == this.material) {
			return false;
		} else if (material == Material.ICE) {
			return false;
		} else {
			return side == 1 ? true : super.isSideVisible(blockView, x, y, z, side);
		}
	}

	@Override
	public Box getCollisionShape(World world, int x, int y, int z) {
		return null;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderType() {
		return 4;
	}

	@Override
	public int getDroppedItemId(int blockMeta, Random random) {
		return 0;
	}

	@Override
	public int getDroppedItemCount(Random random) {
		return 0;
	}

	private Vec3d getFlow(BlockView world, int x, int y, int z) {
		Vec3d vec3d = Vec3d.createCached(0.0, 0.0, 0.0);
		int i = this.getLiquidDepth(world, x, y, z);

		for (int j = 0; j < 4; j++) {
			int k = x;
			int l = y;
			int m = z;
			if (j == 0) {
				k--;
			}

			if (j == 1) {
				m--;
			}

			if (j == 2) {
				k++;
			}

			if (j == 3) {
				m++;
			}

			int n = this.getLiquidDepth(world, k, l, m);
			if (n < 0) {
				if (!world.getMaterial(k, l, m).blocksMovement()) {
					n = this.getLiquidDepth(world, k, l - 1, m);
					if (n >= 0) {
						int o = n - (i - 8);
						vec3d = vec3d.add((k - x) * o, (l - y) * o, (m - z) * o);
					}
				}
			} else if (n >= 0) {
				int p = n - i;
				vec3d = vec3d.add((k - x) * p, (l - y) * p, (m - z) * p);
			}
		}

		if (world.getBlockMeta(x, y, z) >= 8) {
			int var13 = false;
			if (var13 || this.isSolidFace(world, x, y, z - 1, 2)) {
				var13 = true;
			}

			if (var13 || this.isSolidFace(world, x, y, z + 1, 3)) {
				var13 = true;
			}

			if (var13 || this.isSolidFace(world, x - 1, y, z, 4)) {
				var13 = true;
			}

			if (var13 || this.isSolidFace(world, x + 1, y, z, 5)) {
				var13 = true;
			}

			if (var13 || this.isSolidFace(world, x, y + 1, z - 1, 2)) {
				var13 = true;
			}

			if (var13 || this.isSolidFace(world, x, y + 1, z + 1, 3)) {
				var13 = true;
			}

			if (var13 || this.isSolidFace(world, x - 1, y + 1, z, 4)) {
				var13 = true;
			}

			if (var13 || this.isSolidFace(world, x + 1, y + 1, z, 5)) {
				var13 = true;
			}

			if (var13) {
				vec3d = vec3d.normalize().add(0.0, -6.0, 0.0);
			}
		}

		return vec3d.normalize();
	}

	@Override
	public void applyVelocity(World world, int x, int y, int z, Entity entity, Vec3d velocity) {
		Vec3d vec3d = this.getFlow(world, x, y, z);
		velocity.x = velocity.x + vec3d.x;
		velocity.y = velocity.y + vec3d.y;
		velocity.z = velocity.z + vec3d.z;
	}

	@Override
	public int getTickRate() {
		if (this.material == Material.WATER) {
			return 5;
		} else {
			return this.material == Material.LAVA ? 30 : 0;
		}
	}

	@Environment(EnvType.CLIENT)
	@Override
	public float getLuminance(BlockView blockView, int x, int y, int z) {
		float f = blockView.getLuminance(x, y, z);
		float g = blockView.getLuminance(x, y + 1, z);
		return f > g ? f : g;
	}

	@Override
	public void onTick(World world, int x, int y, int z, Random random) {
		super.onTick(world, x, y, z, random);
	}

	@Environment(EnvType.CLIENT)
	@Override
	public int getRenderLayer() {
		return this.material == Material.WATER ? 1 : 0;
	}

	@Environment(EnvType.CLIENT)
	@Override
	public void randomDisplayTick(World world, int x, int y, int z, Random random) {
		if (this.material == Material.WATER && random.nextInt(64) == 0) {
			int i = world.getBlockMeta(x, y, z);
			if (i > 0 && i < 8) {
				world.playSound(x + 0.5F, y + 0.5F, z + 0.5F, "liquid.water", random.nextFloat() * 0.25F + 0.75F, random.nextFloat() * 1.0F + 0.5F);
			}
		}

		if (this.material == Material.LAVA && world.getMaterial(x, y + 1, z) == Material.AIR && !world.isOpaque(x, y + 1, z) && random.nextInt(100) == 0) {
			double d = x + random.nextFloat();
			double e = y + this.maxY;
			double f = z + random.nextFloat();
			world.addParticle("lava", d, e, f, 0.0, 0.0, 0.0);
		}
	}

	@Environment(EnvType.CLIENT)
	public static double getFlowingAngle(BlockView view, int x, int y, int z, Material material) {
		Object object = null;
		if (material == Material.WATER) {
			object = ((LiquidBlock)Block.FLOWING_WATER).getFlow(view, x, y, z);
		}

		if (material == Material.LAVA) {
			object = ((LiquidBlock)Block.FLOWING_LAVA).getFlow(view, x, y, z);
		}

		return ((Vec3d)object).x == 0.0 && ((Vec3d)object).z == 0.0 ? -1000.0 : Math.atan2(((Vec3d)object).z, ((Vec3d)object).x) - (Math.PI / 2);
	}

	@Override
	public void onPlaced(World world, int x, int y, int z) {
		this.checkBlockCollisions(world, x, y, z);
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		this.checkBlockCollisions(world, x, y, z);
	}

	private void checkBlockCollisions(World world, int x, int y, int z) {
		if (world.getBlockId(x, y, z) == this.id) {
			if (this.material == Material.LAVA) {
				int i = 0;
				if (i != 0 || world.getMaterial(x, y, z - 1) == Material.WATER) {
					i = 1;
				}

				if (i != 0 || world.getMaterial(x, y, z + 1) == Material.WATER) {
					i = 1;
				}

				if (i != 0 || world.getMaterial(x - 1, y, z) == Material.WATER) {
					i = 1;
				}

				if (i != 0 || world.getMaterial(x + 1, y, z) == Material.WATER) {
					i = 1;
				}

				if (i != 0 || world.getMaterial(x, y + 1, z) == Material.WATER) {
					i = 1;
				}

				if (i != 0) {
					int j = world.getBlockMeta(x, y, z);
					if (j == 0) {
						world.setBlock(x, y, z, Block.OBSIDIAN.id);
					} else if (j <= 4) {
						world.setBlock(x, y, z, Block.COBBLESTONE.id);
					}

					this.fizz(world, x, y, z);
				}
			}
		}
	}

	protected void fizz(World world, int x, int y, int z) {
		world.playSound(x + 0.5F, y + 0.5F, z + 0.5F, "random.fizz", 0.5F, 2.6F + (world.random.nextFloat() - world.random.nextFloat()) * 0.8F);

		for (int i = 0; i < 8; i++) {
			world.addParticle("largesmoke", x + Math.random(), y + 1.2, z + Math.random(), 0.0, 0.0, 0.0);
		}
	}
}
